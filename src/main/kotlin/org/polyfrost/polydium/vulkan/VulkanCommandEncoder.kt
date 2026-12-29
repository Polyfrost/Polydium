package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import java.util.function.Supplier
import org.polyfrost.polydium.client.PolydiumToggles
import org.polyfrost.polydium.gl.PendingGl
import org.polyfrost.polydium.client.perf.VulkanDeferral
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler
import java.util.OptionalInt
import java.util.OptionalLong
import org.polyfrost.polydium.vulkan.compat.RenderArea
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.CommandEncoderBackend
import com.mojang.blaze3d.systems.GpuQuery
import org.polyfrost.polydium.vulkan.compat.GpuFormat
import org.polyfrost.polydium.vulkan.compat.GpuQueryPool
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.backend.api.RenderPassBackend
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor
import org.polyfrost.polydium.vulkan.compat.TransientMemory
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import java.nio.ByteBuffer
import java.nio.LongBuffer
import java.util.Objects
import java.util.Optional
import java.util.OptionalDouble
import org.joml.Vector4f
import org.joml.Vector4fc
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.KHRDynamicRendering
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkBufferCopy
import org.lwjgl.vulkan.VkBufferImageCopy
import org.lwjgl.vulkan.VkClearAttachment
import org.lwjgl.vulkan.VkClearColorValue
import org.lwjgl.vulkan.VkClearDepthStencilValue
import org.lwjgl.vulkan.VkClearRect
import org.lwjgl.vulkan.VkClearValue
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkCommandBufferBeginInfo
import org.lwjgl.vulkan.VkDependencyInfo
import org.lwjgl.vulkan.VkFramebufferCreateInfo
import org.lwjgl.vulkan.VkImageCopy
import org.lwjgl.vulkan.VkImageSubresourceLayers
import org.lwjgl.vulkan.VkImageSubresourceRange
import org.lwjgl.vulkan.VkMemoryBarrier2
import org.lwjgl.vulkan.VkRect2D
import org.lwjgl.vulkan.VkRenderPassBeginInfo
import org.lwjgl.vulkan.VkRenderingAttachmentInfo
import org.lwjgl.vulkan.VkRenderingInfo
import org.lwjgl.vulkan.VkSemaphoreCreateInfo
import org.lwjgl.vulkan.VkSemaphoreTypeCreateInfo
import org.lwjgl.vulkan.VkSemaphoreWaitInfo
import org.lwjgl.vulkan.VkSubpassBeginInfo
import org.lwjgl.vulkan.VkMemoryBarrier2.Buffer
import org.slf4j.LoggerFactory

// open so that mixins can cast to the interfaces they add
open class VulkanCommandEncoder(private val device: VulkanDevice) : CommandEncoderBackend, Destroyable {
    private val transientMemory: VulkanTransientMemory
    private val submitSemaphore: Long

    @JvmField internal var currentSubmitIndex = 2L
    private var completedSubmitIndex = 0L
    private val checkpointStorage: CheckpointExtension.CheckpointStorage
    private var submissionBuilder: VulkanQueue.Submission
    private val destroyQueue = DestructionQueue<Destroyable>(MAX_SUBMITS_IN_FLIGHT) { it.destroy() }
    private val lateCallbacks = ArrayDeque<Runnable>()
    private val commandPools = Array(MAX_SUBMITS_IN_FLIGHT) { VulkanCommandPool(device, device.graphicsQueue()) }
    private var currentInitCommandBuffer: VkCommandBuffer? = null
    private var currentCommandBuffer: VkCommandBuffer? = null
    private var currentRenderPass: VulkanRenderPass? = null
    private val freeDescriptorPools: MutableList<DescriptorPool> = ArrayList()
    private var currentDescriptorPool: DescriptorPool? = null
    private var unusedTexture: GpuTexture? = null
    private var unusedView: GpuTextureView? = null

    init {
        this.transientMemory = VulkanTransientMemory(device, this)
        val baseStack = MemoryStack.stackGet()
        val stack = baseStack.push()

        try {
            val semaphoreTypeCreateInfo = VkSemaphoreTypeCreateInfo.calloc(stack).`sType$Default`()
            semaphoreTypeCreateInfo.semaphoreType(1)
            semaphoreTypeCreateInfo.initialValue(this.currentSubmitIndex - 1L)
            val semaphoreCreateInfo = VkSemaphoreCreateInfo.calloc(stack).`sType$Default`()
            semaphoreCreateInfo.pNext(semaphoreTypeCreateInfo)
            val semaphoreHandlePtr = stack.callocLong(1)
            VulkanUtils.crashIfFailure(
                device, VK12.vkCreateSemaphore(device.vkDevice(), semaphoreCreateInfo, null, semaphoreHandlePtr), "Failed to create submit VkSemaphore"
            )
            this.submitSemaphore = semaphoreHandlePtr.get(0)
        } finally {
            stack.close()
        }

        this.checkpointStorage = device.checkpointExtension().createStorage(device, device.graphicsQueue(), MAX_SUBMITS_IN_FLIGHT)
        this.submissionBuilder = device.graphicsQueue().beginSubmit()
        this.transientMemory.beginSubmit()
    }

    internal fun finishFinalSubmit() {
        if (!this.device.isLost()) {
            try {
                if ((this.currentCommandBuffer != null || this.currentInitCommandBuffer != null) && this.currentRenderPass == null) {
                    LoggerFactory.getLogger("polydium/vulkan").warn("Ending open Vulkan command buffer before device shutdown")
                    this.endCommandBuffer()
                }
                this.transientMemory.endSubmit()
                this.submissionBuilder.close()
            } catch (exception: RuntimeException) {
                if (!this.device.isLost()) {
                    throw exception
                }
                LoggerFactory.getLogger("polydium/vulkan").warn("Couldn't finish final Vulkan submit during shutdown", exception)
            }
        }
    }

    override fun destroy() {
        this.releaseUnusedAttachment()
        this.device.graphicsQueue().waitIdle()
        this.destroyQueue.close()
        this.transientMemory.destroy()
        this.destroyQueue.close()

        for (i in 0 until MAX_SUBMITS_IN_FLIGHT) {
            this.commandPools[i].destroy()
        }

        this.currentDescriptorPool?.destroy()

        this.freeDescriptorPools.forEach { it.destroy() }
        VK12.vkDestroySemaphore(this.device.vkDevice(), this.submitSemaphore, null)
    }

    fun queueForDestroy(destroyable: Destroyable) {
        this.destroyQueue.add(destroyable)
    }

    private fun currentCommandPool(): VulkanCommandPool = this.commandPools[(this.currentSubmitIndex % MAX_SUBMITS_IN_FLIGHT).toInt()]

    fun allocateAndBeginTransientCommandBuffer(): VkCommandBuffer {
        val stack = MemoryStack.stackPush()

        val var4: VkCommandBuffer
        try {
            val commandBuffer = this.currentCommandPool().allocateBuffer()
            val beginInfo = VkCommandBufferBeginInfo.calloc(stack).`sType$Default`()
            beginInfo.flags(1)
            VulkanUtils.crashIfFailure(this.device, VK12.vkBeginCommandBuffer(commandBuffer, beginInfo), "Failed to begin VkCommandBuffer")
            var4 = commandBuffer
        } finally {
            stack.close()
        }

        return var4
    }

    /**
     * Command buffer for raw OpenGL calls, outside of any render pass. An open one goes on with its next command.
     */
    fun commandBufferForGl(): VkCommandBuffer {
        if (!PendingGl.any) {
            this.currentRenderPass?.interrupt()
            this.commandBuffer()
            PendingGl.any = true
        }
        return this.currentCommandBuffer ?: this.commandBuffer()
    }

    /**
     * Readies a texture for raw OpenGL calls, which can't happen within a render pass.
     */
    fun useForGl(texture: GpuTexture) {
        this.currentRenderPass?.interrupt()
        this.prepareForGl(texture)
    }

    private fun prepareForGl(texture: GpuTexture) {
        if (this is VulkanDeferral.Host) this.`polydium$use`(texture)
    }

    /**
     * Whether a render pass has the command buffer, which one that raw OpenGL calls interrupted doesn't.
     */
    private fun rendering(): Boolean = this.currentRenderPass?.interrupted == false

    fun commandBuffer(): VkCommandBuffer {
        if (PendingGl.any) PendingGl.flush()
        val current = this.currentCommandBuffer
        if (current != null) {
            return current
        } else if (this.rendering()) {
            error("Cannot start command buffer while inside RenderPass")
        } else {
            val commandBuffer = this.allocateAndBeginTransientCommandBuffer()
            this.currentCommandBuffer = commandBuffer
            return commandBuffer
        }
    }

    fun objectInitCommandBuffer(): VkCommandBuffer {
        val current = this.currentInitCommandBuffer
        if (current != null) {
            return current
        } else {
            val commandBuffer = this.allocateAndBeginTransientCommandBuffer()
            this.currentInitCommandBuffer = commandBuffer
            return commandBuffer
        }
    }

    fun endCommandBuffer() {
        if (PendingGl.any) PendingGl.flush()
        val initCommandBuffer = this.currentInitCommandBuffer
        val commandBuffer = this.currentCommandBuffer
        if (commandBuffer != null || initCommandBuffer != null) {
            if (this.rendering()) {
                error("Cannot end command buffer while inside RenderPass")
            } else {
                if (initCommandBuffer != null) {
                    val stack = MemoryStack.stackPush()
                    try {
                        memoryBarrier(initCommandBuffer, stack)
                    } finally {
                        stack.close()
                    }

                    VulkanUtils.crashIfFailure(this.device, VK12.vkEndCommandBuffer(initCommandBuffer), "Failed to end VkCommandBuffer")
                    this.submissionBuilder.executeCommands(initCommandBuffer)
                    this.currentInitCommandBuffer = null
                }

                if (commandBuffer != null) {
                    VulkanUtils.crashIfFailure(this.device, VK12.vkEndCommandBuffer(commandBuffer), "Failed to end VkCommandBuffer")
                    this.submissionBuilder.executeCommands(commandBuffer)
                    this.currentCommandBuffer = null
                }
            }
        }
    }

    fun waitSemaphore(vkSemaphore: Long, value: Long, stageMask: Long) {
        if (this.rendering()) {
            error("Cannot add semaphore operation while inside RenderPass")
        } else {
            this.endCommandBuffer()
            this.submissionBuilder.waitSemaphore(vkSemaphore, value, stageMask)
        }
    }

    fun execute(commandBuffer: VkCommandBuffer) {
        if (this.rendering()) {
            error("Cannot execute command buffer while inside RenderPass")
        } else {
            this.endCommandBuffer()
            this.submissionBuilder.executeCommands(commandBuffer)
        }
    }

    fun signalSemaphore(vkSemaphore: Long, value: Long, stageMask: Long) {
        if (this.rendering()) {
            error("Cannot add semaphore operation while inside RenderPass")
        } else {
            this.endCommandBuffer()
            this.submissionBuilder.signalSemaphore(vkSemaphore, value, stageMask)
        }
    }

    private fun memoryBarrier(stack: MemoryStack) {
        memoryBarrier(this.commandBuffer(), stack)
    }

    fun currentSubmitIndex(): Long = this.currentSubmitIndex

    fun submit() {
        this.endCommandBuffer()
        this.transientMemory.endSubmit()
        this.signalSemaphore(this.submitSemaphore, this.currentSubmitIndex, 65536L)
        val descriptorPool = this.currentDescriptorPool
        if (descriptorPool != null) {
            this.retireDescriptorPool(descriptorPool)
            this.currentDescriptorPool = null
        }

        this.submissionBuilder.close()
        this.submissionBuilder = this.device.graphicsQueue().beginSubmit()
        this.currentSubmitIndex++
        if (!this.awaitSubmitCompletion(this.currentSubmitIndex - MAX_SUBMITS_IN_FLIGHT, 5000000000L)) {
            val checkpoints = this.device.checkpointExtension().retrieveCheckpoints(false)
            error("5s timeout reached when waiting for VK semaphore: ${VulkanUtils.formatCheckpoints(checkpoints)}")
        } else {
            this.currentCommandPool().reset()
            while (this.currentRenderPass == null && this.lateCallbacks.isNotEmpty()) this.lateCallbacks.removeFirst().run()
            this.destroyQueue.rotate()
            this.checkpointStorage.rotate()
            this.transientMemory.beginSubmit()
        }
    }

    private fun retireDescriptorPool(pool: DescriptorPool) {
        this.queueForDestroy {
            pool.reset()
            this.freeDescriptorPools.add(pool)
        }
    }

    fun allocateDescriptorSet(setLayout: Long): Long {
        val current = this.currentDescriptorPool
        if (current != null) {
            val set = current.allocateSet(setLayout)
            if (set != 0L) {
                return set
            }

            this.retireDescriptorPool(current)
        }

        val pool = if (this.freeDescriptorPools.isEmpty()) DescriptorPool(this.device)
        else this.freeDescriptorPools.removeAt(this.freeDescriptorPools.size - 1)
        this.currentDescriptorPool = pool
        val set = pool.allocateSet(setLayout)
        if (set == 0L) {
            error("Failed to allocate descriptor set from new pool")
        }

        return set
    }

    fun transientMemory(): TransientMemory = this.transientMemory

    fun createRenderPass(descriptor: RenderPassDescriptor): RenderPassBackend {
        val colorAttachments = descriptor.colorAttachments()
        val colorTextures = arrayOfNulls<VulkanGpuTextureView>(colorAttachments.size)

        for (i in colorAttachments.indices) {
            val attachment = colorAttachments[i]
            colorTextures[i] = if (attachment != null) attachment.textureView.vulkanRenderTarget() else null
        }

        val depthAttachment = descriptor.depthAttachment()
        this.device.instance().debug().beginDebugGroup(this.commandBuffer(), descriptor.label())
        this.checkpointStorage.recordCheckpoint(this.commandBuffer(), CheckpointExtension.CheckpointType.BEGIN_RENDER_PASS, descriptor.label())
        val stack = MemoryStack.stackPush()

        try {
            var width = 0
            var height = 0
            if (!colorAttachments.isEmpty()) {
                for (colorAttachment in colorAttachments) {
                    if (colorAttachment != null) {
                        val colorTexture = colorAttachment.textureView
                        width = colorTexture.getWidth(0)
                        height = colorTexture.getHeight(0)
                    }
                }
            } else if (depthAttachment != null) {
                width = depthAttachment.textureView.getWidth(0)
                height = depthAttachment.textureView.getHeight(0)
            }

            val vkRenderArea = VkRect2D.calloc(stack)

            val renderArea = descriptor.renderArea ?: error("Render pass has no render area")

            vkRenderArea.extent().set(renderArea.width, renderArea.height)
            vkRenderArea.offset().set(renderArea.x, renderArea.y)
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled) {
                GpuProfiler.pass(descriptor.label())
                GpuProfiler.beginPass(this.commandBuffer())
            }
            if (!this.device.dynamicRendering()) {
                this.beginLegacyRenderPass(stack, descriptor, colorTextures, depthAttachment, vkRenderArea, width, height)
            } else {
                val colorAttachmentInfo = VkRenderingAttachmentInfo.calloc(colorAttachments.size, stack)

                for (i in colorAttachments.indices) {
                    (colorAttachmentInfo.position(i)).`sType$Default`()
                    val colorTexture = colorTextures[i]
                    val attachment = colorAttachments[i]
                    if (colorTexture != null && attachment != null) {
                        colorAttachmentInfo.imageView(colorTexture.vkImageView())
                        colorAttachmentInfo.imageLayout(1)
                        colorAttachmentInfo.storeOp(0)
                        val clearValue = attachment.clearValue
                        if (clearValue.isPresent) {
                            val color = clearValue.get()
                            val vkClearColor = VulkanUtils.putArgb(VkClearColorValue.calloc(stack), color)
                            colorAttachmentInfo.loadOp(1)
                            colorAttachmentInfo.clearValue(VkClearValue.calloc(stack).color(vkClearColor))
                        } else {
                            colorAttachmentInfo.loadOp(0)
                        }
                    } else {
                        colorAttachmentInfo.imageView(0L)
                        colorAttachmentInfo.imageLayout(0)
                        colorAttachmentInfo.storeOp(1)
                        colorAttachmentInfo.loadOp(2)
                    }
                }

                colorAttachmentInfo.position(0)
                val renderingInfo = VkRenderingInfo.calloc(stack).`sType$Default`()
                renderingInfo.renderArea(vkRenderArea)
                renderingInfo.layerCount(1)
                renderingInfo.viewMask(0)
                renderingInfo.pColorAttachments(colorAttachmentInfo)
                if (depthAttachment != null) {
                    val depthAttachmentInfo = VkRenderingAttachmentInfo.calloc(stack).`sType$Default`()
                    val vulkanDepthAttachment = depthAttachment.textureView.vulkan()
                    depthAttachmentInfo.imageView(vulkanDepthAttachment.vkImageView())
                    depthAttachmentInfo.imageLayout(1)
                    depthAttachmentInfo.storeOp(0)
                    val clearValue = depthAttachment.clearValue
                    if (clearValue.isPresent) {
                        val color = clearValue.asDouble
                        val vkClearColor = VkClearDepthStencilValue.calloc(stack).depth(color.toFloat())
                        depthAttachmentInfo.loadOp(1)
                        depthAttachmentInfo.clearValue(VkClearValue.calloc(stack).depthStencil(vkClearColor))
                    } else {
                        depthAttachmentInfo.loadOp(0)
                    }

                    renderingInfo.pDepthAttachment(depthAttachmentInfo)
                }

                KHRDynamicRendering.vkCmdBeginRenderingKHR(this.commandBuffer(), renderingInfo)
            }
            if (profiled) {
                GpuProfiler.end(this.commandBuffer())
            }

            val renderPass = VulkanRenderPass(
                this.device, this, this.commandBuffer(), this.checkpointStorage, renderArea, width, height, depthAttachment != null, descriptor.label()
            )
            this.currentRenderPass = renderPass
            renderPass.begun(descriptor)
            return renderPass
        } finally {
            stack.close()
        }
    }

    fun submitRenderPass() {
        val renderPass = this.currentRenderPass
        if (renderPass == null) {
            error("Cannot submit a renderpass if one hasn't been started!")
        } else {
            if (!renderPass.interrupted) VulkanRendering.endRendering(this.device, this.commandBuffer())
            this.device.instance().debug().endDebugGroup(this.commandBuffer())
            this.checkpointStorage.recordCheckpoint(this.commandBuffer(), CheckpointExtension.CheckpointType.END_RENDER_PASS, renderPass.getLabel())
            this.currentRenderPass = null
            val stack = MemoryStack.stackPush()

            try {
                this.memoryBarrier(stack)
            } finally {
                stack.close()
            }
        }
    }

    /**
     * Ends rendering in the middle of a pass, so that something else can be recorded.
     */
    fun interruptRenderPass(descriptor: RenderPassDescriptor) {
        VulkanRendering.endRendering(this.device, this.commandBuffer())
        val stack = MemoryStack.stackPush()
        try {
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
        if (this is VulkanDeferral.Host) this.`polydium$forgetOpenPass`()
        for (attachment in descriptor.colorAttachments()) {
            if (attachment != null) this.prepareForGl(attachment.textureView.texture())
        }
        descriptor.depthAttachment()?.let { this.prepareForGl(it.textureView.texture()) }
    }

    /**
     * Goes on with a pass after [interruptRenderPass], keeping what was drawn.
     */
    fun continueRenderPass(descriptor: RenderPassDescriptor): VkCommandBuffer {
        val commandBuffer = this.commandBuffer()
        val area = descriptor.renderArea ?: error("Render pass has no render area")
        val stack = MemoryStack.stackPush()
        try {
            val colors = descriptor.colorAttachments()
            val colorInfo = VkRenderingAttachmentInfo.calloc(colors.size, stack)
            for (i in colors.indices) {
                val info = colorInfo.get(i).`sType$Default`()
                colors[i]?.let { load(info, it.textureView) }
            }
            val renderingInfo = VkRenderingInfo.calloc(stack).`sType$Default`().layerCount(1).pColorAttachments(colorInfo)
            renderingInfo.renderArea().offset().set(area.x, area.y)
            renderingInfo.renderArea().extent().set(area.width, area.height)
            descriptor.depthAttachment()?.let { renderingInfo.pDepthAttachment(load(VkRenderingAttachmentInfo.calloc(stack).`sType$Default`(), it.textureView)) }
            KHRDynamicRendering.vkCmdBeginRenderingKHR(commandBuffer, renderingInfo)
        } finally {
            stack.close()
        }
        if (this is VulkanDeferral.Host) this.`polydium$rememberOpenPass`(descriptor)
        return commandBuffer
    }

    private fun load(info: VkRenderingAttachmentInfo, view: GpuTextureView): VkRenderingAttachmentInfo {
        return info.imageView(view.vulkan().vkImageView()).imageLayout(VK12.VK_IMAGE_LAYOUT_GENERAL).loadOp(VK12.VK_ATTACHMENT_LOAD_OP_LOAD).storeOp(VK12.VK_ATTACHMENT_STORE_OP_STORE)
    }

    // 26.4-snapshot-1's path for devices without VK_KHR_dynamic_rendering
    private fun beginLegacyRenderPass(
        stack: MemoryStack,
        descriptor: RenderPassDescriptor,
        colorTextures: Array<VulkanGpuTextureView?>,
        depthAttachment: RenderPassDescriptor.Attachment<OptionalDouble>?,
        renderArea: VkRect2D,
        width: Int,
        height: Int
    ) {
        var firstColor: GpuTexture? = null
        for (colorTexture in colorTextures) {
            if (colorTexture != null) {
                firstColor = colorTexture.texture()
                break
            }
        }

        val attachments = stack.callocLong(colorTextures.size + 1)
        val clearValues = VkClearValue.calloc(colorTextures.size + 1, stack)
        val colorAttachments = descriptor.colorAttachments()

        for (i in colorTextures.indices) {
            val clearValue = clearValues.get()
            val colorTexture = colorTextures[i]
            val attachment = colorAttachments[i]
            if (colorTexture == null || attachment == null) {
                // Framebuffers can't hold a null view, so unused slots write to a throwaway image
                attachments.put(this.unusedAttachment(firstColor ?: throw NullPointerException("Render pass has no used color attachment"), width, height))
            } else {
                attachments.put(colorTexture.vkImageView())
                attachment.clearValue.ifPresent { color -> VulkanUtils.putArgb(clearValue.color(), color) }
            }
        }

        if (depthAttachment != null) {
            attachments.put(depthAttachment.textureView.vulkan().vkImageView())
            val clearValue = clearValues.get()
            depthAttachment.clearValue.ifPresent { depth -> clearValue.depthStencil().depth(depth.toFloat()) }
        }

        attachments.flip()
        clearValues.flip()
        val renderPass = this.device.renderPassCache().getRenderPass(descriptor, if (firstColor == null) 0 else RenderPassCache.format(firstColor))
        val framebufferInfo = VkFramebufferCreateInfo.calloc(stack).`sType$Default`()
            .renderPass(renderPass)
            .pAttachments(attachments)
            .width(width)
            .height(height)
            .layers(1)
        val pointer = stack.callocLong(1)
        VulkanUtils.crashIfFailure(this.device, VK12.vkCreateFramebuffer(this.device.vkDevice(), framebufferInfo, null, pointer), "Failed to create VkFramebuffer")
        val framebuffer = pointer.get(0)
        this.queueForDestroy { VK12.vkDestroyFramebuffer(this.device.vkDevice(), framebuffer, null) }
        val beginInfo = VkRenderPassBeginInfo.calloc(stack).`sType$Default`()
            .renderPass(renderPass)
            .framebuffer(framebuffer)
            .renderArea(renderArea)
            .pClearValues(clearValues)
        VK12.vkCmdBeginRenderPass2(this.commandBuffer(), beginInfo, VkSubpassBeginInfo.calloc(stack).`sType$Default`().contents(0))
    }

    private fun unusedAttachment(like: GpuTexture, width: Int, height: Int): Long {
        var texture = this.unusedTexture
        var view = this.unusedView
        val format = like.vulkan().gpuFormat()
        if (texture == null || view == null || (texture as VulkanGpuTexture).gpuFormat() != format || texture.getWidth(0) != width || texture.getHeight(0) != height) {
            this.releaseUnusedAttachment()
            texture = this.device.createTexture({ "Unused color attachment" }, GpuTexture.USAGE_RENDER_ATTACHMENT, format, width, height, 1, 1)
            this.unusedTexture = texture
            view = this.device.createTextureView(texture)
            this.unusedView = view
        }

        return view.vulkan().vkImageView()
    }

    private fun releaseUnusedAttachment() {
        this.unusedView?.close()
        this.unusedView = null
        this.unusedTexture?.close()
        this.unusedTexture = null
    }

    private fun clearColorTextureUnsynced(stack: MemoryStack, colorTexture: GpuTexture, clearColor: Vector4fc) {
        val vkClearColor = VulkanUtils.putArgb(VkClearColorValue.calloc(stack), clearColor)
        val subresourceRange = VkImageSubresourceRange.calloc(stack)
        subresourceRange.baseMipLevel(0)
        subresourceRange.levelCount(colorTexture.mipLevels)
        subresourceRange.baseArrayLayer(0)
        subresourceRange.layerCount(1)
        subresourceRange.aspectMask(1)
        VK12.vkCmdClearColorImage(this.commandBuffer(), colorTexture.vulkan().vkImage(), 1, vkClearColor, subresourceRange)
    }

    fun clearDepthTextureUnsynced(stack: MemoryStack, depthTexture: GpuTexture, clearDepth: Double) {
        val vkClearDepth = VkClearDepthStencilValue.calloc(stack).depth(clearDepth.toFloat())
        val subresourceRange = VkImageSubresourceRange.calloc(stack)
        subresourceRange.baseMipLevel(0)
        subresourceRange.levelCount(depthTexture.mipLevels)
        subresourceRange.baseArrayLayer(0)
        subresourceRange.layerCount(1)
        subresourceRange.aspectMask(2)
        VK12.vkCmdClearDepthStencilImage(this.commandBuffer(), depthTexture.vulkan().vkImage(), 1, vkClearDepth, subresourceRange)
    }

    fun clearColorTexture(colorTexture: GpuTexture, clearColor: Vector4fc) {
        PendingGl.cleared(clearColor, Double.NaN)
        val stack = MemoryStack.stackPush()

        try {
            this.clearColorTextureUnsynced(stack, colorTexture, clearColor)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    fun clearColorAndDepthTextures(colorTexture: GpuTexture, clearColor: Vector4fc, depthTexture: GpuTexture, clearDepth: Double) {
        PendingGl.cleared(clearColor, clearDepth)
        val stack = MemoryStack.stackPush()

        try {
            this.clearColorTextureUnsynced(stack, colorTexture, clearColor)
            this.clearDepthTextureUnsynced(stack, depthTexture, clearDepth)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    fun clearColorAndDepthTextures(
        colorTexture: GpuTexture,
        clearColor: Vector4fc,
        depthTexture: GpuTexture,
        clearDepth: Double,
        regionX: Int,
        regionY: Int,
        regionWidth: Int,
        regionHeight: Int
    ) {
        val colorTextureView = this.device.createTextureView(colorTexture, 0, 1)
        try {
            val depthTextureView = this.device.createTextureView(depthTexture, 0, 1)
            try {
                val stack = MemoryStack.stackPush()

                try {
                    PendingGl.hidden = true
                    try {
                        this.createRenderPass(
                            RenderPassDescriptor.create { "ClearColorDepthTextures" }
                                .withColorAttachment(colorTextureView)
                                .withDepthAttachment(depthTextureView)
                                .withRenderArea(RenderArea(0, 0, colorTexture.getWidth(0), colorTexture.getHeight(0)))
                        )
                    } finally {
                        PendingGl.hidden = false
                    }

                    assert(this.currentRenderPass != null)

                    val rects = VkClearRect.calloc(1, stack)
                    rects.baseArrayLayer(0)
                    rects.layerCount(1)
                    rects.rect().offset().set(regionX, regionY)
                    rects.rect().extent().set(regionWidth, regionHeight)
                    val attachments = VkClearAttachment.calloc(2, stack)
                    val colorClearValue = VkClearValue.calloc(stack)
                    VulkanUtils.putArgb(colorClearValue.color(), clearColor)
                    attachments.aspectMask(1)
                    attachments.clearValue(colorClearValue)
                    val depthClearValue = VkClearValue.calloc(stack)
                    val clearValue = depthClearValue.depthStencil()
                    clearValue.depth(clearDepth.toFloat())
                    attachments.position(1)
                    attachments.aspectMask(2)
                    attachments.clearValue(depthClearValue)
                    attachments.position(0)
                    VK12.vkCmdClearAttachments(this.commandBuffer(), attachments, rects)
                    this.submitRenderPass()
                    PendingGl.cleared(clearColor, clearDepth)
                } finally {
                    stack.close()
                }
            } finally {
                depthTextureView.close()
            }
        } finally {
            colorTextureView.close()
        }
    }

    override fun clearDepthTexture(depthTexture: GpuTexture, clearDepth: Double) {
        PendingGl.cleared(null, clearDepth)
        val stack = MemoryStack.stackPush()

        try {
            this.clearDepthTextureUnsynced(stack, depthTexture, clearDepth)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    override fun writeToBuffer(destination: GpuBufferSlice, data: ByteBuffer) {
        val destBuffer = destination.buffer().uncheckedCast<VulkanGpuBuffer>()
        val stagingBuffer = this.transientMemory.uploadStaging(data, 1L, 16)
        val stack = MemoryStack.stackPush()

        try {
            val regions = VkBufferCopy.calloc(1, stack)
                .srcOffset(stagingBuffer.offset())
                .dstOffset(destination.offset())
                .size(data.remaining().toLong())
            VK12.vkCmdCopyBuffer(this.commandBuffer(), stagingBuffer.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), destBuffer.vkBuffer(), regions)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    override fun copyToBuffer(source: GpuBufferSlice, target: GpuBufferSlice) {
        val stack = MemoryStack.stackPush()

        try {
            val copyInfo = VkBufferCopy.calloc(1, stack)
            copyInfo.srcOffset(source.offset())
            copyInfo.dstOffset(target.offset())
            copyInfo.size(source.length())
            VK12.vkCmdCopyBuffer(this.commandBuffer(), source.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), target.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), copyInfo)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    fun writeToTexture(
        destination: GpuTexture,
        source: ByteBuffer,
        mipLevel: Int,
        depthOrLayer: Int,
        destX: Int,
        destY: Int,
        width: Int,
        height: Int
    ) {
        val stagingBuffer = this.transientMemory.uploadStaging(source, 1L, 16)
        val stack = MemoryStack.stackPush()

        try {
            val region = VkBufferImageCopy.calloc(1, stack)
            region.bufferOffset(stagingBuffer.offset())
            region.bufferRowLength(width)
            region.bufferImageHeight(height)
            val imageSubresource = region.imageSubresource()
            imageSubresource.aspectMask(1)
            imageSubresource.mipLevel(mipLevel)
            imageSubresource.baseArrayLayer(depthOrLayer)
            imageSubresource.layerCount(1)
            region.imageOffset().set(destX, destY, 0)
            region.imageExtent().set(width, height, 1)
            VK12.vkCmdCopyBufferToImage(
                this.commandBuffer(), stagingBuffer.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), destination.vulkan().vkImage(), 1, region
            )
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    fun copyBufferToTexture(
        source: GpuBufferSlice,
        sourceX: Int,
        sourceY: Int,
        sourceWidth: Int,
        sourceHeight: Int,
        destination: GpuTexture,
        destinationX: Int,
        destinationY: Int,
        copyWidth: Int,
        copyHeight: Int,
        mipLevel: Int,
        arrayLayer: Int
    ) {
        val texelSize = destination.vulkan().gpuFormat().blockSize()
        val skipTexels = sourceX + sourceY.toLong() * sourceWidth
        val skipBytes = skipTexels * texelSize
        val stack = MemoryStack.stackPush()

        try {
            val region = VkBufferImageCopy.calloc(1, stack)
            region.bufferOffset(source.offset() + skipBytes)
            region.bufferRowLength(sourceWidth)
            region.bufferImageHeight(sourceHeight)
            val imageSubresource = region.imageSubresource()
            imageSubresource.aspectMask(1)
            imageSubresource.mipLevel(mipLevel)
            imageSubresource.baseArrayLayer(arrayLayer)
            imageSubresource.layerCount(1)
            region.imageOffset().set(destinationX, destinationY, 0)
            region.imageExtent().set(copyWidth, copyHeight, 1)
            VK12.vkCmdCopyBufferToImage(this.commandBuffer(), source.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), destination.vulkan().vkImage(), 1, region)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    override fun copyTextureToBuffer(source: GpuTexture, destination: GpuBuffer, offset: Long, callback: Runnable, mipLevel: Int) {
        this.copyTextureToBuffer(source, destination, offset, callback, mipLevel, 0, 0, source.getWidth(mipLevel), source.getHeight(mipLevel))
    }

    override fun copyTextureToBuffer(
        source: GpuTexture,
        destination: GpuBuffer,
        offset: Long,
        callback: Runnable,
        mipLevel: Int,
        x: Int,
        y: Int,
        width: Int,
        height: Int
    ) {
        val stack = MemoryStack.stackPush()

        try {
            val copy = VkBufferImageCopy.calloc(1, stack)
            copy.bufferOffset(offset)
            val subresource = copy.imageSubresource()
            subresource.aspectMask(VulkanConst.formatAspectMask(source.vulkan().gpuFormat()))
            subresource.mipLevel(mipLevel)
            subresource.baseArrayLayer(0)
            subresource.layerCount(1)
            copy.imageOffset().set(x, y, 0)
            copy.imageExtent().set(width, height, 1)
            copy.bufferRowLength(width)
            copy.bufferImageHeight(height)
            VK12.vkCmdCopyImageToBuffer(this.commandBuffer(), source.vulkan().vkImage(), 1, destination.uncheckedCast<VulkanGpuBuffer>().vkBuffer(), copy)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }

        this.queueForDestroy {
            if (!this.device.isLost()) {
                // raw OpenGL calls can submit within a render pass, where the callbacks of others can't use the encoder yet
                if (this.currentRenderPass == null) callback.run() else this.lateCallbacks.add(callback)
            } else if (callback is LossAwareCallback) {
                callback.onDeviceLost()
            }
        }
    }

    interface LossAwareCallback : Runnable {
        fun onDeviceLost()
    }

    override fun copyTextureToTexture(
        source: GpuTexture,
        destination: GpuTexture,
        mipLevel: Int,
        destX: Int,
        destY: Int,
        sourceX: Int,
        sourceY: Int,
        width: Int,
        height: Int
    ) {
        val vulkanSrc = source.vulkan()
        val vulkanDst = destination.vulkan()
        val stack = MemoryStack.stackPush()

        try {
            val subresourceLayers = VkImageSubresourceLayers.calloc(stack)
            subresourceLayers.mipLevel(mipLevel)
            subresourceLayers.baseArrayLayer(0)
            subresourceLayers.layerCount(1)
            subresourceLayers.aspectMask(VulkanConst.formatAspectMask(source.vulkan().gpuFormat()))
            val regions = VkImageCopy.calloc(1, stack)
            regions.srcOffset().set(sourceX, sourceY, 0)
            regions.dstOffset().set(destX, destY, 0)
            regions.extent().set(width, height, 1)
            regions.srcSubresource(subresourceLayers)
            regions.dstSubresource(subresourceLayers)
            VK12.vkCmdCopyImage(this.commandBuffer(), vulkanSrc.vkImage(), 1, vulkanDst.vkImage(), 1, regions)
            this.memoryBarrier(stack)
        } finally {
            stack.close()
        }
    }

    fun awaitSubmitCompletion(submitIndex: Long, timeoutNS: Long): Boolean {
        if (this.completedSubmitIndex >= submitIndex) {
            return true
        } else if (submitIndex == this.currentSubmitIndex && timeoutNS == 0L) {
            return false
        } else {
            // GL fences can be waited on mid-frame, which MappableRingBuffer does once a GuiRenderer renders over 3 times in one frame
            if (submitIndex == this.currentSubmitIndex) {
                this.submit()
            }

            val stack = MemoryStack.stackPush()

            val var9: Boolean
            try {
                val waitInfo = VkSemaphoreWaitInfo.calloc(stack).`sType$Default`()
                waitInfo.pSemaphores(stack.longs(this.submitSemaphore))
                waitInfo.pValues(stack.longs(submitIndex))
                waitInfo.semaphoreCount(1)
                val result = VK12.vkWaitSemaphores(this.device.vkDevice(), waitInfo, timeoutNS)
                VulkanUtils.crashIfFailure(this.device, result, "Failed to wait for semaphore")
                val completed = result == 0
                if (completed) {
                    this.completedSubmitIndex = submitIndex
                }

                var9 = completed
            } finally {
                stack.close()
            }

            return var9
        }
    }

    override fun createFence(): GpuFence {
        return object : GpuFence {
            private val submitIndex: Long
            private var completed: Boolean

            init {
                Objects.requireNonNull(this@VulkanCommandEncoder)
                this.submitIndex = this@VulkanCommandEncoder.currentSubmitIndex
                this.completed = false
            }

            override fun awaitCompletion(timeoutMs: Long): Boolean {
                if (!this.completed) {
                    this.completed = this@VulkanCommandEncoder.awaitSubmitCompletion(this.submitIndex, timeoutMs)
                }

                return this.completed
            }

            override fun close() {
                this.completed = true
            }
        }
    }

    fun writeTimestamp(pool: GpuQueryPool?, index: Int) {
        val queryPool = pool.uncheckedCast<VulkanQueryPool>().vkQueryPool()
        VK12.vkResetQueryPool(this.device.vkDevice(), queryPool, index, 1)
        VulkanSync.writeTimestamp(this.commandBuffer(), 65536L, queryPool, index)
    }

    fun getTimestampNow(): Long {
        val stack = MemoryStack.stackPush()

        val var5: Long
        try {
            val queryPool = this.device.createTimestampQueryPool(1).uncheckedCast<VulkanQueryPool>()
            try {
                val commandBuffer = this.allocateAndBeginTransientCommandBuffer()
                VulkanSync.writeTimestamp(commandBuffer, 0L, queryPool.vkQueryPool(), 0)
                VulkanUtils.crashIfFailure(this.device, VK12.vkEndCommandBuffer(commandBuffer), "Failed to end VkCommandBuffer")

                val submit = this.device.graphicsQueue().beginSubmit()
                try {
                    submit.executeCommands(commandBuffer)
                } finally {
                    submit.close()
                }

                val timestampPtr = stack.callocLong(1)
                VulkanUtils.crashIfFailure(
                    this.device, VK12.vkGetQueryPoolResults(this.device.vkDevice(), queryPool.vkQueryPool(), 0, 1, timestampPtr, 0L, 3), "Cannot fetch current timestamp"
                )
                var5 = timestampPtr.get(0)
            } finally {
                queryPool.close()
            }
        } finally {
            stack.close()
        }

        return var5
    }

    override fun createRenderPass(label: Supplier<String>, colorTexture: GpuTextureView, clearColor: OptionalInt): RenderPassBackend = this.createRenderPass(label, colorTexture, clearColor, null, OptionalDouble.empty())

    override fun createRenderPass(
        label: Supplier<String>,
        colorTexture: GpuTextureView,
        clearColor: OptionalInt,
        depthTexture: GpuTextureView?,
        clearDepth: OptionalDouble
    ): RenderPassBackend {
        val descriptor = RenderPassDescriptor.create(label)
            .withColorAttachment(colorTexture, if (clearColor.isPresent) Optional.of(argb(clearColor.asInt)) else Optional.empty())
            .withRenderArea(RenderArea(0, 0, colorTexture.getWidth(0), colorTexture.getHeight(0)))
        if (depthTexture != null) {
            descriptor.withDepthAttachment(depthTexture, clearDepth)
        }

        return this.createRenderPass(descriptor)
    }

    override fun isInRenderPass(): Boolean = this.currentRenderPass != null

    override fun clearColorTexture(colorTexture: GpuTexture, clearColor: Int) {
        this.clearColorTexture(colorTexture, argb(clearColor))
    }

    override fun clearColorAndDepthTextures(colorTexture: GpuTexture, clearColor: Int, depthTexture: GpuTexture, clearDepth: Double) {
        this.clearColorAndDepthTextures(colorTexture, argb(clearColor), depthTexture, clearDepth)
    }

    override fun clearColorAndDepthTextures(
        colorTexture: GpuTexture,
        clearColor: Int,
        depthTexture: GpuTexture,
        clearDepth: Double,
        regionX: Int,
        regionY: Int,
        regionWidth: Int,
        regionHeight: Int
    ) {
        this.clearColorAndDepthTextures(colorTexture, argb(clearColor), depthTexture, clearDepth, regionX, regionY, regionWidth, regionHeight)
    }

    override fun mapBuffer(buffer: GpuBufferSlice, read: Boolean, write: Boolean): GpuBuffer.MappedView = buffer.buffer().uncheckedCast<VulkanGpuBuffer>().map(buffer.offset(), buffer.length(), read, write)

    override fun writeToTexture(
        destination: GpuTexture,
        source: NativeImage,
        mipLevel: Int,
        depthOrLayer: Int,
        destX: Int,
        destY: Int,
        width: Int,
        height: Int,
        sourceX: Int,
        sourceY: Int
    ) {
        val texelSize = source.format().components()
        val start = (sourceX + sourceY.toLong() * source.width) * texelSize
        val length = ((height - 1).toLong() * source.width + width) * texelSize
        val data = MemoryUtil.memByteBuffer(source.pointer + start, length.toInt())
        val staging = this.transientMemory.uploadStaging(data, texelSize.toLong(), 16)
        this.copyBufferToTexture(staging, 0, 0, source.width, height, destination, destX, destY, width, height, mipLevel, depthOrLayer)
    }

    override fun writeToTexture(
        destination: GpuTexture,
        source: ByteBuffer,
        format: NativeImage.Format,
        mipLevel: Int,
        depthOrLayer: Int,
        destX: Int,
        destY: Int,
        width: Int,
        height: Int
    ) {
        this.writeToTexture(destination, source, mipLevel, depthOrLayer, destX, destY, width, height)
    }

    private var warnedLeakedRenderPass = false

    fun closeLeakedRenderPass() {
        val leaked = this.currentRenderPass ?: return
        if (!this.warnedLeakedRenderPass) {
            this.warnedLeakedRenderPass = true
            LoggerFactory.getLogger("polydium/vulkan").warn("Render pass '{}' was never closed, closing it", leaked.getLabel().get())
        }
        leaked.close()
    }

    override fun presentTexture(texture: GpuTextureView) {
        this.device.presentTexture(texture)
    }

    override fun timerQueryBegin(): GpuQuery = CpuTimerQuery()

    override fun timerQueryEnd(query: GpuQuery) {
        query.uncheckedCast<CpuTimerQuery>().elapsed = System.nanoTime() - query.uncheckedCast<CpuTimerQuery>().start
    }

    private class CpuTimerQuery : GpuQuery {
        @JvmField val start = System.nanoTime()

        @JvmField var elapsed = -1L

        override fun getValue(): OptionalLong = if (this.elapsed < 0L) OptionalLong.empty() else OptionalLong.of(this.elapsed)

        override fun close() {
        }
    }

    private fun argb(color: Int): Vector4fc = Vector4f(((color shr 16) and 0xFF) / 255.0F, ((color shr 8) and 0xFF) / 255.0F, (color and 0xFF) / 255.0F, (color ushr 24) / 255.0F)

    companion object {
        @JvmField val MAX_SUBMITS_IN_FLIGHT: Int = Math.max(2, Math.min(4, PolydiumToggles.framesInFlight))

        @JvmStatic fun memoryBarrier(commandBuffer: VkCommandBuffer, stack: MemoryStack) {
            val memoryBarrier = VkMemoryBarrier2.calloc(1, stack).`sType$Default`()
            memoryBarrier.srcStageMask(65536L)
            memoryBarrier.srcAccessMask(98304L)
            memoryBarrier.dstStageMask(65536L)
            memoryBarrier.dstAccessMask(98304L)
            val depInfo = VkDependencyInfo.calloc(stack).`sType$Default`()
            depInfo.pMemoryBarriers(memoryBarrier)
            VulkanSync.pipelineBarrier(commandBuffer, depInfo)
        }
    }
}
