package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.commands.RenderPass.RenderArea
import com.mojang.renderpearl.api.commands.RenderPassDescriptor
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder
import com.mojang.renderpearl.backend.vulkan.VulkanDebug
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass
import com.mojang.renderpearl.backend.vulkan.checkpoints.CheckpointExtension
//?} else {
/*import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder
import org.polyfrost.polydium.vulkan.VulkanDebug
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer
import org.polyfrost.polydium.vulkan.VulkanGpuTexture
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView
import org.polyfrost.polydium.vulkan.VulkanRenderPass
import org.polyfrost.polydium.vulkan.VulkanRendering
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import org.polyfrost.polydium.vulkan.compat.RenderArea
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor
*///?}
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import net.fabricmc.loader.api.FabricLoader
import org.joml.Vector4f
import org.joml.Vector4fc
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.KHRDynamicRendering
import org.lwjgl.vulkan.KHRSynchronization2
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkClearAttachment
import org.lwjgl.vulkan.VkClearRect
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDependencyInfo
import org.lwjgl.vulkan.VkImageMemoryBarrier2
import org.lwjgl.vulkan.VkMemoryBarrier2
import org.lwjgl.vulkan.VkRect2D
import org.lwjgl.vulkan.VkRenderingAttachmentInfo
import org.lwjgl.vulkan.VkRenderingInfo
//? if >= 26.4 {
import com.mojang.renderpearl.backend.vulkan.VulkanUtils
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkFramebufferCreateInfo
import org.lwjgl.vulkan.VkRenderPassBeginInfo
import org.lwjgl.vulkan.VkSubpassBeginInfo
import org.lwjgl.vulkan.VkSubpassEndInfo
import java.nio.LongBuffer
//?}

import java.nio.ByteBuffer
import java.util.Locale
import java.util.Optional
import java.util.OptionalDouble
import java.util.function.Supplier

class VulkanDeferral(private val host: Host) {
    private val pendingRanges = PendingRanges()
    private var deferDepth = 0
    private val clears = Reference2ObjectOpenHashMap<GpuTexture, Clear>()
    private val sampledClears = ReferenceOpenHashSet<GpuTexture>()
    private var barrierPending = false
    private var uploadBuffer = 0L
    private var uploadStart = 0L
    private var uploadEnd = 0L
    private var readBuffer = 0L
    private var readStart = 0L
    private var readEnd = 0L
    private var suspendedPass: VulkanRenderPass? = null
    private var suspendedDescriptor: RenderPassDescriptor? = null
    private var openDescriptor: RenderPassDescriptor? = null
    private var openPassContinued = false
    private var openPassSampledAttachment = false
    private var endingSuspendedPass = false
    private var releasingLayouts = false
    private val layouts = Reference2IntOpenHashMap<GpuTexture>()

    private class Clear(val color: Vector4fc?, val depth: Double)

    interface Host {
        fun `polydium$currentCommandBuffer`(): VkCommandBuffer?

        fun `polydium$currentRenderPass`(): VulkanRenderPass?

        fun `polydium$setCurrentRenderPass`(pass: VulkanRenderPass?)

        fun `polydium$device`(): VulkanDevice

        fun `polydium$checkpointStorage`(): CheckpointExtension.CheckpointStorage

        fun `polydium$clearColorUnsynced`(stack: MemoryStack, colorTexture: GpuTexture, clearColor: Vector4fc)

        fun `polydium$clearDepthUnsynced`(stack: MemoryStack, depthTexture: GpuTexture, clearDepth: Double)

        fun `polydium$memoryBarrier`(stack: MemoryStack)

        fun `polydium$sampled`(view: GpuTextureView)

        fun `polydium$endSuspendedPass`()

        fun `polydium$forgetOpenPass`()

        fun `polydium$submitRenderPass`()

        //? if < 26.4 {
        /*fun `polydium$dynamicRendering`(): Boolean

        fun `polydium$beginLegacyRenderPass`(stack: MemoryStack, descriptor: RenderPassDescriptor, renderArea: VkRect2D)
        *///?}

        fun `polydium$commandBuffer`(): VkCommandBuffer = this.`polydium$currentCommandBuffer`() ?: error("No command buffer is recording")

        fun `polydium$general`(texture: GpuTexture) {
        }

        /**
         * Prepares a texture for a blit out of it and returns the layout it is then in.
         */
        fun `polydium$transferSource`(texture: GpuTexture): Int {
            this.`polydium$general`(texture)
            return VK10.VK_IMAGE_LAYOUT_GENERAL
        }

        /**
         * Whether descriptor writes take image layouts from the sampled layout of the texture. Otherwise they all say GENERAL.
         */
        fun `polydium$readOnlySampling`(): Boolean = false

        fun `polydium$sampledLayout`(texture: GpuTexture): Int = VK10.VK_IMAGE_LAYOUT_GENERAL
    }

    init {
        this.layouts.defaultReturnValue(VK10.VK_IMAGE_LAYOUT_GENERAL)
    }

    fun flushBeforeCommand() {
        if (this.endingSuspendedPass || this.releasingLayouts) {
            return
        }
        this.endSuspendedPass()
        if (this.deferDepth == 0) {
            if (!holdClears()) {
                this.releaseLayouts()
                this.flushClears()
            }
            this.flushBarrier()
        }
    }

    fun touched(texture: GpuTexture?) {
        if (texture != null && this.clears.containsKey(texture)) {
            this.flushClears { pending -> pending === texture }
        }
    }

    fun flushBeforeEnd() {
        this.endSuspendedPass()
        // Later command buffers run after this one on the same queue, so a held clear can still fold into
        // the next frame's pass. Gnetum clears its back buffer after the last use in a frame.
        if (holdClears()) {
            this.clears.keys.removeIf { texture -> released(texture) }
            this.sampledClears.removeIf { texture -> released(texture) }
        } else {
            this.flushClears()
        }
        this.flushBarrier()
    }

    fun deferDepthClear(depthTexture: GpuTexture, clearDepth: Double) {
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.discard()
        if (!holdClears()) {
            this.flushClears()
        }
        this.holdClear(depthTexture, Clear(null, clearDepth))
    }

    fun deferColorClear(colorTexture: GpuTexture, clearColor: Vector4fc) {
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.discard()
        if (!holdClears()) {
            this.flushClears()
        }
        this.holdClear(colorTexture, Clear(Vector4f(clearColor), 0.0))
    }

    fun deferPairedDepthClear(depthTexture: GpuTexture, clearDepth: Double) {
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.discard()
        this.holdClear(depthTexture, Clear(null, clearDepth))
    }

    private fun holdClear(texture: GpuTexture, clear: Clear) {
        this.clears.put(texture, clear)
        if (this.sampledClears.contains(texture)) {
            this.touched(texture)
        }
    }

    fun clearOnLoad(descriptor: RenderPassDescriptor): RenderPassDescriptor {
        if (this.clears.isEmpty()) {
            return descriptor
        }
        if (this.canContinue(descriptor)) {
            return descriptor
        }
        val hold = holdClears() && restartable(descriptor)
        if (hold && !this.attachesCleared(descriptor)) {
            return descriptor
        }

        val area = area(descriptor)
        //? if >= 26.4 {
        val attachments = ArrayList<RenderPassDescriptor.Attachment>(descriptor.attachments())
        for (index in attachments.indices) {
            val attachment = attachments[index]
            val view = attachment.textureView()
            val texture = view.texture()
            val pending = this.clears.get(texture)
            if (pending == null || !coversTexture(view, texture, area) || hasStencil(texture)) {
                continue
            }
            if (attachment.load() && attachment.clearValue() == null) {
                val clear = RenderPassDescriptor.Attachment.ClearValue(pending.color ?: Vector4f(), pending.depth.toFloat(), 0)
                attachments.set(index, RenderPassDescriptor.Attachment(view, true, attachment.store(), clear))
            }
            this.clears.remove(texture)
        }
        //?} else {
        /*val colors = ArrayList<RenderPassDescriptor.Attachment<Optional<Vector4fc>>?>(descriptor.colorAttachments())
        var depth: RenderPassDescriptor.Attachment<OptionalDouble>? = descriptor.depthAttachment()
        for (index in colors.indices) {
            val color = colors[index]
            val texture = color?.textureView?.texture()
            val clearColor = if (texture == null) null else this.clears.get(texture)?.color
            if (color == null || clearColor == null || !coversTexture(color.textureView, texture, area)) {
                continue
            }
            if (color.clearValue.isEmpty) {
                colors.set(index, RenderPassDescriptor.Attachment(color.textureView, Optional.of(clearColor)))
            }
            this.clears.remove(texture)
        }
        val depthTexture = depth?.textureView?.texture()
        val pendingDepth = if (depthTexture == null) null else this.clears.get(depthTexture)
        if (depth != null && pendingDepth != null && coversTexture(depth.textureView, depthTexture, area)) {
            if (depth.clearValue.isEmpty) {
                depth = RenderPassDescriptor.Attachment(depth.textureView, OptionalDouble.of(pendingDepth.depth))
            }
            this.clears.remove(depthTexture)
        }
        *///?}
        if (hold) {
            this.flushClears { texture -> attaches(descriptor, texture) }
        } else {
            this.flushClears()
        }
        //? if >= 26.4 {
        return RenderPassDescriptor(descriptor.label(), descriptor.layout(), attachments, area)
        //?} else {
        /*return replaced(descriptor, colors, depth, area)
        *///?}
    }

    private fun attachesCleared(descriptor: RenderPassDescriptor): Boolean = this.clears.keys.any { texture -> attaches(descriptor, texture) }

    //? if >= 26.4 {
    private fun restartable(descriptor: RenderPassDescriptor): Boolean = descriptor.layout().subpasses().size == 1 && descriptor.attachments().all { attachment -> attachment.store() }
    //?} else {
    /*@Suppress("FunctionOnlyReturningConstant", "UnusedParameter") // depends on the pass on newer versions
    private fun restartable(descriptor: RenderPassDescriptor): Boolean = true
    *///?}

    //? if < 26.4 {
    /*private fun replaced(descriptor: RenderPassDescriptor, colors: List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>?>, depth: RenderPassDescriptor.Attachment<OptionalDouble>?, area: RenderArea): RenderPassDescriptor {
        //? if >= 26.3 {
        // the constructor takes null for unused attachments, but isn't annotated for it
        @Suppress("UNCHECKED_CAST")
        val attachments = colors as List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>>
        return RenderPassDescriptor(descriptor.label(), attachments, depth, area)
        //?} else {
        /^val replaced = RenderPassDescriptor.create(descriptor.label())
        replaced.colorAttachments = colors
        replaced.depthAttachment = depth
        replaced.renderArea = area
        return replaced
        ^///?}
    }
    *///?}

    fun continueSuspendedPass(descriptor: RenderPassDescriptor): VulkanRenderPass? {
        val suspended = this.suspendedPass
        if (suspended == null || !this.canContinue(descriptor)) {
            if (RenderPassStats.ENABLED && suspended != null) {
                RenderPassStats.refused(suspended./*? if >= 26.2 {*/label/*?} else {*//*getLabel()*//*?}*/, descriptor.label(), if (this.barrierPending) "upload barrier pending" else "attachments, area or clear differ")
            }
            return null
        }
        if (RenderPassStats.ENABLED) {
            RenderPassStats.merged()
        }

        //? if >= 26.4 {
        val depthAttachment = depthAttachment(descriptor)
        val clearValue = depthAttachment?.clearValue()
        var depthClear = if (clearValue == null) OptionalDouble.empty() else OptionalDouble.of(clearValue.depth().toDouble())
        val depthView = depthAttachment?.textureView()
        //?} else {
        /*val depthAttachment = descriptor.depthAttachment()
        var depthClear = if (depthAttachment == null) OptionalDouble.empty() else depthAttachment.clearValue
        val depthView = depthAttachment?.textureView
        *///?}
        val pendingDepth = if (depthView == null) null else this.clears.remove(depthView.texture())
        if (pendingDepth != null && depthClear.isEmpty) {
            depthClear = OptionalDouble.of(pendingDepth.depth)
        }

        val commandBuffer = this.recordingBuffer()
        val checkpointStorage = this.host.`polydium$checkpointStorage`()
        val device = this.host.`polydium$device`()
        val previousLabel = suspended./*? if >= 26.2 {*/label/*?} else {*//*getLabel()*//*?}*/
        val debug = device.instance().debug()
        debug.endDebugGroup(commandBuffer)
        checkpointStorage.recordCheckpoint(commandBuffer, CheckpointExtension.CheckpointType.END_RENDER_PASS, previousLabel)
        debug.beginDebugGroup(commandBuffer, descriptor.label())
        checkpointStorage.recordCheckpoint(commandBuffer, CheckpointExtension.CheckpointType.BEGIN_RENDER_PASS, descriptor.label())
        this.suspendedPass = null
        this.suspendedDescriptor = null
        this.openDescriptor = descriptor
        this.openPassContinued = true
        this.openPassSampledAttachment = false
        //? if >= 26.4 {
        val pass = VulkanRenderPass(device, this.host.uncheckedCast<VulkanCommandEncoder>(), commandBuffer, checkpointStorage, area(descriptor), outputWidth(descriptor), outputHeight(descriptor), descriptor.label())
        //?} else {
        /*val pass = VulkanRenderPass(device, this.host.uncheckedCast<VulkanCommandEncoder>(), commandBuffer, checkpointStorage, area(descriptor), outputWidth(descriptor), outputHeight(descriptor), descriptor.depthAttachment() != null, descriptor.label())
        *///?}
        this.host.`polydium$setCurrentRenderPass`(pass)
        if (GpuProfileFlag.ENABLED && GpuProfiler.recording) {
            GpuProfiler.passContinued()
        }
        if (depthClear.isPresent && depthView != null) {
            clearDepthInPass(commandBuffer, area(descriptor), depthClear.asDouble.toFloat(), depthView.texture())
        }
        return pass
    }

    fun rememberDescriptor(descriptor: RenderPassDescriptor) {
        if (!this.sampledClears.isEmpty()) {
            this.sampledClears.removeIf { texture -> attaches(descriptor, texture) }
        }
        //? if >= 26.4 {
        this.openDescriptor = if (descriptor.layout().subpasses().size == 1) descriptor else null
        //?} else {
        /*this.openDescriptor = descriptor
        *///?}
        this.openPassContinued = false
        this.openPassSampledAttachment = false
        if (RenderPassStats.ENABLED) {
            RenderPassStats.begun()
        }
    }

    fun submitted() {
        if (RenderPassStats.ENABLED) {
            RenderPassStats.submit()
        }
    }

    // Iris passes do their own barriers and can swap attachments behind our back, so they never take part in suspend/resume
    fun forgetOpenPass() {
        this.openDescriptor = null
    }

    fun suspendPass(): Boolean {
        val current = this.host.`polydium$currentRenderPass`()
        if (current == null || this.openDescriptor == null || this.endingSuspendedPass) {
            return false
        }
        if (this.openPassSampledAttachment) {
            this.openDescriptor = null
            return false
        }
        if (this.suspendedPass != null) {
            error("A render pass is already suspended")
        }
        this.suspendedPass = current
        this.suspendedDescriptor = this.openDescriptor
        this.openDescriptor = null
        this.host.`polydium$setCurrentRenderPass`(null)
        return true
    }

    fun sampled(view: GpuTextureView) {
        val descriptor = this.openDescriptor
        if (descriptor == null) {
            return
        }
        val texture = view.texture()
        val pendingClear = this.clears.containsKey(texture)
        val attached = attaches(descriptor, texture)
        val current = this.layouts.getInt(texture)
        val readable = current == VK10.VK_IMAGE_LAYOUT_GENERAL || (!attached && readOnly(current))
        if (attached && !pendingClear) {
            this.openPassSampledAttachment = true
        }
        if (pendingClear) {
            this.sampledClears.add(texture)
        }
        if (pendingClear || !readable || (attached && this.openPassContinued)) {
            this.openPassContinued = false
            this.restartPass(descriptor, texture, attached, attached && !pendingClear)
        }
    }

    fun beginUpload(destination: GpuBufferSlice, data: ByteBuffer) {
        this.deferDepth++
        val buffer = destination.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer()
        val start = destination.offset()
        val end = start + data.remaining()
        if (this.overlapsPending(buffer, start, end)) {
            this.flushBarrier()
        }
        this.uploadBuffer = buffer
        this.uploadStart = start
        this.uploadEnd = end
        this.readBuffer = 0L
    }

    fun beginCopy(source: GpuBufferSlice, target: GpuBufferSlice) {
        this.deferDepth++
        val sourceBuffer = source.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer()
        val targetBuffer = target.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer()
        val sourceStart = source.offset()
        val sourceEnd = sourceStart + source.length()
        val targetStart = target.offset()
        val targetEnd = targetStart + source.length()
        if (this.overlapsPending(sourceBuffer, sourceStart, sourceEnd) || this.overlapsPending(targetBuffer, targetStart, targetEnd)) {
            this.flushBarrier()
        }
        this.uploadBuffer = targetBuffer
        this.uploadStart = targetStart
        this.uploadEnd = targetEnd
        this.readBuffer = sourceBuffer
        this.readStart = sourceStart
        this.readEnd = sourceEnd
    }

    fun beginTimestamp() {
        this.deferDepth++
    }

    fun endDeferred() {
        this.deferDepth--
    }

    fun deferUploadBarrier() {
        this.pendingRanges.add(this.uploadBuffer, this.uploadStart, this.uploadEnd, this.readBuffer, this.readStart, this.readEnd)
        this.barrierPending = true
    }

    private fun canContinue(descriptor: RenderPassDescriptor): Boolean {
        val previous = this.suspendedDescriptor
        if (previous == null || this.suspendedPass == null || this.barrierPending) {
            return false
        }
        var depthClearElsewhere = true
        if (!this.clears.isEmpty()) {
            for (entry in this.clears.reference2ObjectEntrySet()) {
                if (holdClears() && !attaches(descriptor, entry.key)) {
                    continue
                }
                if (entry.value.color != null) {
                    return false
                }
                depthClearElsewhere = false
            }
        }
        //? if >= 26.4 {
        if (!area(descriptor).equals(area(previous)) || descriptor.layout().subpasses().size != 1 || !descriptor.layout().equals(previous.layout())) {
            return false
        }
        val depthIndex = descriptor.layout().subpass(0).depthStencilAttachment()
        for (index in 0 until descriptor.attachments().size) {
            val attachment = descriptor.attachments()[index]
            val previousAttachment = previous.attachments()[index]
            if (attachment.textureView() !== previousAttachment.textureView() || !previousAttachment.store()) {
                return false
            }
            if (attachment.clearValue() != null && (index != depthIndex || hasStencil(attachment.textureView().texture()))) {
                return false
            }
        }
        val depth = depthAttachment(descriptor)
        if (depth == null) {
            return depthClearElsewhere
        }
        return depthClearElsewhere || (this.clears.containsKey(depth.textureView().texture()) && coversTexture(depth.textureView(), depth.textureView().texture(), area(descriptor)))
        //?} else {
        /*if (!area(descriptor).equals(area(previous)) || descriptor.colorAttachments().size != previous.colorAttachments().size) {
            return false
        }
        for (index in 0 until descriptor.colorAttachments().size) {
            val color = descriptor.colorAttachments()[index]
            val previousColor = previous.colorAttachments()[index]
            if (color == null || previousColor == null) {
                if (color !== previousColor) {
                    return false
                }
                continue
            }
            if (color.textureView !== previousColor.textureView || color.clearValue.isPresent) {
                return false
            }
        }
        val depth = descriptor.depthAttachment()
        val previousDepth = previous.depthAttachment()
        if (depth == null || previousDepth == null) {
            return depth === previousDepth && depthClearElsewhere
        }
        if (depth.textureView !== previousDepth.textureView) {
            return false
        }
        return depthClearElsewhere || (this.clears.containsKey(depth.textureView.texture()) && coversTexture(depth.textureView, depth.textureView.texture(), area(descriptor)))
        *///?}
    }

    private fun restartPass(descriptor: RenderPassDescriptor, sampled: GpuTexture, attached: Boolean, pinGeneral: Boolean) {
        if (RenderPassStats.ENABLED) {
            RenderPassStats.split(this.host.`polydium$currentRenderPass`()?./*? if >= 26.2 {*/label/*?} else {*//*getLabel()*//*?}*/)
        }
        val commandBuffer = this.recordingBuffer()
        val area = area(descriptor)
        //? if >= 26.4 {
        val attachments = ArrayList<RenderPassDescriptor.Attachment>(descriptor.attachments().size)
        for (attachment in descriptor.attachments()) {
            attachments.add(RenderPassDescriptor.Attachment(attachment.textureView(), true, true, null))
        }
        val loaded = RenderPassDescriptor(descriptor.label(), descriptor.layout(), attachments, area)
        //?} else {
        /*var depth: RenderPassDescriptor.Attachment<OptionalDouble>? = descriptor.depthAttachment()
        if (depth != null) {
            depth = RenderPassDescriptor.Attachment(depth.textureView, OptionalDouble.empty())
        }
        val colors = ArrayList<RenderPassDescriptor.Attachment<Optional<Vector4fc>>?>(descriptor.colorAttachments())
        for (index in colors.indices) {
            val color = colors[index]
            if (color != null && color.clearValue.isPresent) {
                colors.set(index, RenderPassDescriptor.Attachment(color.textureView, Optional.empty()))
            }
        }
        val loaded = replaced(descriptor, colors, depth, area)
        *///?}
        this.endRendering(commandBuffer)
        this.touched(sampled)
        val current = this.layouts.getInt(sampled)
        var target = if (attached || !this.host.`polydium$readOnlySampling`()) VK10.VK_IMAGE_LAYOUT_GENERAL else readOnlyLayout(sampled)
        if (current == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            target = current
        } else if (target == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            this.layouts.removeInt(sampled)
        } else {
            this.layouts.put(sampled, target)
        }
        if (pinGeneral && persistLayouts()) {
            this.layouts.put(sampled, VK10.VK_IMAGE_LAYOUT_GENERAL)
        }
        val stack = MemoryStack.stackPush()
        try {
            if (current == target) {
                timedMemoryBarrier(commandBuffer, stack)
            } else {
                restartBarrier(commandBuffer, stack, sampled, current, target)
            }
            val renderArea = VkRect2D.calloc(stack)
            renderArea.offset().set(area.x, area.y)
            renderArea.extent().set(area.width, area.height)
            //? if >= 26.4 {
            this.beginLoadedPass(stack, commandBuffer, loaded, renderArea)
            //?} else {
            /*if (this.host.`polydium$dynamicRendering`()) {
                this.beginLoadedRendering(stack, commandBuffer, loaded, renderArea)
            } else {
                this.host.`polydium$beginLegacyRenderPass`(stack, loaded, renderArea)
            }
            *///?}
        } finally {
            stack.close()
        }
    }

    //? if >= 26.4 {
    private fun beginLoadedPass(stack: MemoryStack, commandBuffer: VkCommandBuffer, descriptor: RenderPassDescriptor, renderArea: VkRect2D) {
        val device = this.host.`polydium$device`()
        val attachments = descriptor.attachments()
        val views = stack.mallocLong(attachments.size)
        for (index in attachments.indices) {
            views.put(index, attachments[index].textureView().uncheckedCast<VulkanGpuTextureView>().vkImageView())
        }
        val renderPass = device.renderpassCache().getRenderPass(descriptor.layout(), attachments)
        val framebufferInfo = VkFramebufferCreateInfo.calloc(stack).`sType$Default`()
            .renderPass(renderPass)
            .pAttachments(views)
            .width(outputWidth(descriptor))
            .height(outputHeight(descriptor))
            .layers(1)
        val pointer = stack.mallocLong(1)
        VulkanUtils.crashIfFailure(device, VK12.vkCreateFramebuffer(device.vkDevice(), framebufferInfo, null, pointer), "Failed to create VkFramebuffer")
        val framebuffer = pointer.get(0)
        this.host.uncheckedCast<VulkanCommandEncoder>().queueForDestroy { VK12.vkDestroyFramebuffer(device.vkDevice(), framebuffer, null) }
        val beginInfo = VkRenderPassBeginInfo.calloc(stack).`sType$Default`()
            .renderPass(renderPass)
            .framebuffer(framebuffer)
            .renderArea(renderArea)
        VK12.vkCmdBeginRenderPass2(commandBuffer, beginInfo, VkSubpassBeginInfo.calloc(stack).`sType$Default`().contents(VK12.VK_SUBPASS_CONTENTS_INLINE))
    }
    //?} else {
    /*private fun beginLoadedRendering(stack: MemoryStack, commandBuffer: VkCommandBuffer, descriptor: RenderPassDescriptor, renderArea: VkRect2D) {
        val colors = descriptor.colorAttachments()
        val colorInfos = VkRenderingAttachmentInfo.calloc(colors.size, stack)
        for (index in colors.indices) {
            val color = colors[index]
            val info = colorInfos.get(index).`sType$Default`()
            if (color == null) {
                info.imageLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED).loadOp(VK10.VK_ATTACHMENT_LOAD_OP_DONT_CARE).storeOp(VK10.VK_ATTACHMENT_STORE_OP_DONT_CARE)
            } else {
                this.loadAttachment(info, color.textureView)
            }
        }
        val renderingInfo = VkRenderingInfo.calloc(stack).`sType$Default`().renderArea(renderArea).layerCount(1).viewMask(0).pColorAttachments(colorInfos)
        val depth = descriptor.depthAttachment()
        if (depth != null) {
            renderingInfo.pDepthAttachment(this.loadAttachment(VkRenderingAttachmentInfo.calloc(stack).`sType$Default`(), depth.textureView))
        }
        KHRDynamicRendering.vkCmdBeginRenderingKHR(commandBuffer, renderingInfo)
    }

    private fun loadAttachment(info: VkRenderingAttachmentInfo, view: GpuTextureView): VkRenderingAttachmentInfo {
        return info.imageView(view.uncheckedCast<VulkanGpuTextureView>().vkImageView())
            .imageLayout(this.layouts.getInt(view.texture()))
            .loadOp(VK10.VK_ATTACHMENT_LOAD_OP_LOAD)
            .storeOp(VK10.VK_ATTACHMENT_STORE_OP_STORE)
    }
    *///?}

    private fun endRendering(commandBuffer: VkCommandBuffer) {
        //? if >= 26.4 {
        val stack = MemoryStack.stackPush()
        try {
            VK12.vkCmdEndRenderPass2(commandBuffer, VkSubpassEndInfo.calloc(stack).`sType$Default`())
        } finally {
            stack.close()
        }
        //?} else if >= 26.2 {
        /*VulkanLegacyRendering.endRendering(this.host.`polydium$device`(), commandBuffer)
        *///?} else {
        /*VulkanRendering.endRendering(this.host.`polydium$device`(), commandBuffer)
        *///?}
    }

    //? if < 26.4 {
    /*fun beginRendering(commandBuffer: VkCommandBuffer, renderingInfo: VkRenderingInfo, descriptor: RenderPassDescriptor) {
        if (!persistLayouts()) {
            return
        }
        val colors = descriptor.colorAttachments()
        val depth = descriptor.depthAttachment()
        val area = area(descriptor)
        val colorInfos = renderingInfo.pColorAttachments()
        val stack = MemoryStack.stackPush()
        try {
            val barriers = VkImageMemoryBarrier2.calloc(colors.size + 1, stack)
            var index = 0
            while (index < colors.size && colorInfos != null) {
                val color = colors[index]
                if (color != null) {
                    this.attach(barriers, colorInfos.get(index), color.textureView, area, VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                }
            index++
            }
            val depthInfo = renderingInfo.pDepthAttachment()
            if (depth != null && depthInfo != null) {
                this.attach(barriers, depthInfo, depth.textureView, area, VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)
            }
            if (barriers.flip().hasRemaining()) {
                VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).`sType$Default`().pImageMemoryBarriers(barriers))
            }
        } finally {
        stack.close()
        }
    }

    private fun attach(barriers: VkImageMemoryBarrier2.Buffer, info: VkRenderingAttachmentInfo, view: GpuTextureView, area: RenderArea, layout: Int) {
        val texture = view.texture()
        val current = this.layouts.getInt(texture)
        if (readOnly(current) || current == VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL) {
            val discard = info.loadOp() == VK10.VK_ATTACHMENT_LOAD_OP_CLEAR && texture.depthOrLayers == 1 && coversTexture(view, texture, area) && !hasStencil(texture)
            this.layouts.put(texture, layout)
            layoutBarrier(barriers.get(), texture, current, discard, layout)
        } else if (current == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            if (this.layouts.containsKey(texture) || info.loadOp() != VK10.VK_ATTACHMENT_LOAD_OP_CLEAR || texture.depthOrLayers != 1 || !coversTexture(view, texture, area) || hasStencil(texture)) {
                return
            }
            this.layouts.keys.removeIf { tracked -> !this.clears.containsKey(tracked) && released(tracked) }
            this.layouts.put(texture, layout)
            layoutBarrier(barriers.get(), texture, current, true, layout)
        }
        info.imageLayout(layout)
    }
    *///?}

    // Switching a shader pack on leaves layouts behind that were tracked without it
    private fun releaseLayouts() {
        if (this.layouts.isEmpty()) {
            return
        }
        val commandBuffer: VkCommandBuffer
        this.releasingLayouts = true
        try {
            commandBuffer = this.host.`polydium$commandBuffer`()
        } finally {
            this.releasingLayouts = false
        }
        this.layouts.reference2IntEntrySet().forEach { entry ->
            if (entry.intValue != VK10.VK_IMAGE_LAYOUT_GENERAL && !released(entry.key)) {
                transition(commandBuffer, entry.key, entry.intValue, false, VK10.VK_IMAGE_LAYOUT_GENERAL)
            }
        }
        this.layouts.clear()
    }

    fun toGeneral(texture: GpuTexture, discard: Boolean) {
        this.touched(texture)
        if (this.layouts.getInt(texture) == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            return
        }
        // Fetching the command buffer can flush a clear of this texture or release every layout
        val commandBuffer = this.host.`polydium$commandBuffer`()
        val current = this.layouts.removeInt(texture)
        if (current == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            return
        }
        transition(commandBuffer, texture, current, discard && !hasStencil(texture), VK10.VK_IMAGE_LAYOUT_GENERAL)
    }

    // AMD decompresses a whole render target on the way to GENERAL, but can blit from it compressed in TRANSFER_SRC
    fun toTransferSource(texture: GpuTexture): Int {
        this.touched(texture)
        if (this.layouts.getInt(texture) == VK10.VK_IMAGE_LAYOUT_GENERAL) {
            return VK10.VK_IMAGE_LAYOUT_GENERAL
        }
        // Fetching the command buffer can flush a clear of this texture or release every layout
        val commandBuffer = this.host.`polydium$commandBuffer`()
        val current = this.layouts.getInt(texture)
        if (current != VK10.VK_IMAGE_LAYOUT_GENERAL && current != VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL) {
            this.layouts.put(texture, VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL)
            transition(commandBuffer, texture, current, false, VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL)
            return VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL
        }
        return current
    }

    fun sampledLayout(texture: GpuTexture): Int {
        val current = this.layouts.getInt(texture)
        return if (readOnly(current)) current else VK10.VK_IMAGE_LAYOUT_GENERAL
    }

    fun endSuspendedPass() {
        val pass = this.suspendedPass
        if (pass == null) {
            return
        }
        if (RenderPassStats.ENABLED) {
            RenderPassStats.split(pass./*? if >= 26.2 {*/label/*?} else {*//*getLabel()*//*?}*/)
        }
        this.suspendedPass = null
        this.suspendedDescriptor = null
        val open = this.host.`polydium$currentRenderPass`()
        this.host.`polydium$setCurrentRenderPass`(pass)
        this.endingSuspendedPass = true
        try {
            this.host.`polydium$submitRenderPass`()
        } finally {
            this.endingSuspendedPass = false
            this.host.`polydium$setCurrentRenderPass`(open)
        }
    }

    private fun flushClears(which: (GpuTexture) -> Boolean = { true }) {
        if (this.clears.isEmpty()) {
            return
        }
        // Taken out of the map before clearing: the host clear calls back into touched() and flushBeforeCommand().
        val textures = ArrayList<GpuTexture>()
        val values = ArrayList<Clear>()
        val iterator = this.clears.reference2ObjectEntrySet().fastIterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (which(entry.key)) {
                textures.add(entry.key)
                values.add(entry.value)
                iterator.remove()
            }
        }
        if (textures.isEmpty()) {
            return
        }
        this.endSuspendedPass()
        val stack = MemoryStack.stackPush()
        try {
            for (index in textures.indices) {
                val texture = textures[index]
                if (released(texture)) {
                    continue
                }
                val color = values[index].color
                // null when nothing has been recorded yet; the clear below then starts one
                val commandBuffer = this.host.`polydium$currentCommandBuffer`()
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.beginFlush(commandBuffer, if (color != null) clearLabel(texture, null) else clearLabel(null, texture))
                if (color != null) {
                    this.host.`polydium$clearColorUnsynced`(stack, texture, color)
                } else {
                    this.host.`polydium$clearDepthUnsynced`(stack, texture, values[index].depth)
                }
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.endFlush(commandBuffer)
            }
            this.host.`polydium$memoryBarrier`(stack)
        } finally {
            stack.close()
        }
    }

    private fun flushBarrier() {
        this.endSuspendedPass()
        if (!this.barrierPending) {
            return
        }
        val commandBuffer = this.host.`polydium$currentCommandBuffer`()
        if (commandBuffer == null) {
            error("Upload barrier pending without a recording command buffer")
        }
        this.barrierPending = false
        this.pendingRanges.clear()
        val stack = MemoryStack.stackPush()
        try {
            timedMemoryBarrier(commandBuffer, stack)
        } finally {
            stack.close()
        }
    }

    private fun recordingBuffer(): VkCommandBuffer = this.host.`polydium$currentCommandBuffer`() ?: error("No command buffer is recording")

    private fun overlapsPending(buffer: Long, start: Long, end: Long): Boolean = this.pendingRanges.overlaps(buffer, start, end)

    //? if >= 26.4 {
    private fun attaches(descriptor: RenderPassDescriptor, texture: GpuTexture?): Boolean {
        if (texture == null) {
            return false
        }
        for (attachment in descriptor.attachments()) {
            if (attachment.textureView().texture() === texture) {
                return true
            }
        }
        return false
    }

    private fun depthAttachment(descriptor: RenderPassDescriptor): RenderPassDescriptor.Attachment? {
        val index = descriptor.layout().subpass(0).depthStencilAttachment()
        return if (index < 0) null else descriptor.attachments()[index]
    }
    //?} else {
    /*private fun attaches(descriptor: RenderPassDescriptor, texture: GpuTexture?): Boolean {
        if (texture == null) {
            return false
        }
        for (color in descriptor.colorAttachments()) {
            if (color != null && color.textureView.texture() === texture) {
                return true
            }
        }
        return descriptor.depthAttachment()?.textureView?.texture() === texture
    }
    *///?}

    private fun coversTexture(view: GpuTextureView, texture: GpuTexture?, area: RenderArea): Boolean = view.texture() === texture && texture.mipLevels == 1 && view.baseMipLevel() == 0 && view.mipLevels() == 1 && area.fillsTexture(view)

    private fun area(descriptor: RenderPassDescriptor): RenderArea {
        //? if >= 26.3 {
        return descriptor.renderArea()
        //?} else {
        /*return descriptor.renderArea ?: error("The pass has no render area")
        *///?}
    }

    private fun clearLabel(color: GpuTexture?, depth: GpuTexture?): Int {
        if (!GpuProfiler.recording) {
            return GpuProfiler.OP_CLEAR
        }
        var name = if (color == null) "" else " ${color.label}"
        if (depth != null) {
            name += " ${depth.label}${if (color == null) "" else " (depth)"}"
        }
        return GpuProfiler.label("clear$name")
    }

    private fun barrierLabel(texture: GpuTexture, from: Int, to: Int): Int = if (GpuProfiler.recording) namedBarrier("${texture.label} $from to $to") else GpuProfiler.OP_BARRIER

    private fun released(texture: GpuTexture): Boolean {
        //? if >= 26.2 {
        return texture.isClosed && texture.uncheckedCast<VulkanGpuTexture>().views == 0
        //?} else {
        /*return texture.isClosed && texture.uncheckedCast<VulkanGpuTexture>().views() == 0
        *///?}
    }

    private fun hasStencil(texture: GpuTexture): Boolean {
        //? if >= 26.2 {
        return texture.format.hasStencilAspect()
        //?} else {
        /*return false
        *///?}
    }

    private fun stages(layout: Int): Long = when (layout) {
        VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL -> COLOR_STAGE
        VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL -> DEPTH_STAGES
        VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL -> KHRSynchronization2.VK_PIPELINE_STAGE_2_VERTEX_SHADER_BIT_KHR or KHRSynchronization2.VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT_KHR
        VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL -> KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT_KHR
        else -> KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR
    }

    private fun access(layout: Int): Long = when (layout) {
        VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL -> COLOR_ACCESS
        VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL -> DEPTH_ACCESS
        VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL, VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL -> KHRSynchronization2.VK_ACCESS_2_SHADER_READ_BIT_KHR
        VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL -> KHRSynchronization2.VK_ACCESS_2_TRANSFER_READ_BIT_KHR
        else -> KHRSynchronization2.VK_ACCESS_2_MEMORY_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR
    }

    // An image in an optimal layout only allows that layout's accesses, so they are all a transition has to wait for.
    private fun layoutBarrier(barrier: VkImageMemoryBarrier2, texture: GpuTexture, current: Int, discard: Boolean, newLayout: Int) {
        // Cached descriptors compare view and sampler only, and the layout is part of what was written.
        if (readOnly(current) || readOnly(newLayout)) {
            VulkanDynamicState.forgetDescriptors()
        }
        val aspect = if (texture.format.hasColorAspect())
            VK10.VK_IMAGE_ASPECT_COLOR_BIT
        else VK10.VK_IMAGE_ASPECT_DEPTH_BIT or (if (hasStencil(texture)) VK10.VK_IMAGE_ASPECT_STENCIL_BIT else 0)
        barrier.`sType$Default`()
            .srcStageMask(stages(current))
            .srcAccessMask(access(current))
            .dstStageMask(stages(newLayout))
            .dstAccessMask(access(newLayout))
            .oldLayout(if (discard) VK10.VK_IMAGE_LAYOUT_UNDEFINED else current)
            .newLayout(newLayout)
            .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
            .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
            .image(texture.uncheckedCast<VulkanGpuTexture>().vkImage())
        barrier.subresourceRange().aspectMask(aspect).baseMipLevel(0).levelCount(texture.mipLevels).baseArrayLayer(0).layerCount(texture.depthOrLayers)
    }

    private fun clearDepthInPass(commandBuffer: VkCommandBuffer, area: RenderArea, depth: Float, texture: GpuTexture) {
        val stack = MemoryStack.stackPush()
        try {
            val rects = VkClearRect.calloc(1, stack)
            rects.baseArrayLayer(0)
            rects.layerCount(1)
            rects.rect().offset().set(area.x, area.y)
            rects.rect().extent().set(area.width, area.height)
            val attachments = VkClearAttachment.calloc(1, stack)
            attachments.aspectMask(VK10.VK_IMAGE_ASPECT_DEPTH_BIT)
            attachments.clearValue().depthStencil().depth(depth)
            if (GpuProfileFlag.ENABLED)
                GpuProfiler.beginFlush(commandBuffer, clearLabel(null, texture))
            VK10.vkCmdClearAttachments(commandBuffer, attachments, rects)
            if (GpuProfileFlag.ENABLED)
                GpuProfiler.endFlush(commandBuffer)
        } finally {
            stack.close()
        }
    }

    private fun transition(commandBuffer: VkCommandBuffer, texture: GpuTexture, current: Int, discard: Boolean, newLayout: Int) {
        val timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, barrierLabel(texture, current, newLayout))
        val stack = MemoryStack.stackPush()
        try {
            val barriers = VkImageMemoryBarrier2.calloc(1, stack)
            layoutBarrier(barriers.get(0), texture, current, discard, newLayout)
            VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).`sType$Default`().pImageMemoryBarriers(barriers))
        } finally {
            stack.close()
        }
        if (timed)
            GpuProfiler.endFlush(commandBuffer)
    }

    // Iris passes and raw commands expect every image in GENERAL
    private fun holdClears(): Boolean = notNvidia() && !IrisShaders.buildingPipeline && !IrisShaders.packInUse()

    private fun timedMemoryBarrier(commandBuffer: VkCommandBuffer, stack: MemoryStack) {
        val timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, namedBarrier("upload or restart"))
        VulkanCommandEncoder.memoryBarrier(commandBuffer, stack)
        if (timed)
            GpuProfiler.endFlush(commandBuffer)
    }

    // One dependency for both: the loaded attachments need the memory barrier, the sampled texture the transition.
    private fun restartBarrier(commandBuffer: VkCommandBuffer, stack: MemoryStack, sampled: GpuTexture, current: Int, target: Int) {
        val timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, barrierLabel(sampled, current, target))
        val images = VkImageMemoryBarrier2.calloc(1, stack)
        layoutBarrier(images.get(0), sampled, current, false, target)
        val memory = VkMemoryBarrier2.calloc(1, stack)
        attachmentWrites(memory.get(0))
        VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).`sType$Default`().pMemoryBarriers(memory).pImageMemoryBarriers(images))
        if (timed)
            GpuProfiler.endFlush(commandBuffer)
    }

    // Attachment-optimal layouts and held clears stay off NVIDIA, which keeps every image in GENERAL, and off while an
    // Iris pack is on, since its passes and raw commands expect GENERAL. 26.4 begins every pass through vanilla's
    // RenderPassCache, whose attachment, initial and final layouts are all GENERAL.
    @Suppress("FunctionOnlyReturningConstant") // depends on the driver on older versions
    private fun persistLayouts(): Boolean {
        //? if >= 26.4 {
        return false
        //?} else {
        /*return notNvidia() && !irisPack()
        *///?}
    }

    companion object {
        private const val COLOR_STAGE = KHRSynchronization2.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT_KHR
        private const val COLOR_ACCESS = KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT_KHR
        private const val DEPTH_STAGES = KHRSynchronization2.VK_PIPELINE_STAGE_2_EARLY_FRAGMENT_TESTS_BIT_KHR or KHRSynchronization2.VK_PIPELINE_STAGE_2_LATE_FRAGMENT_TESTS_BIT_KHR
        private const val DEPTH_ACCESS = KHRSynchronization2.VK_ACCESS_2_DEPTH_STENCIL_ATTACHMENT_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT_KHR

        private val VITRAIL = FabricLoader.getInstance().isModLoaded("vitrail")
        private var nvidia = 0

        private fun notNvidia(): Boolean {
            if (nvidia == 0) {
                val vendor = RawGl.vendor()
                if (vendor == null) {
                    return false
                }
                nvidia = if (vendor.lowercase(Locale.ROOT).contains("nvidia")) 1 else -1
            }
            return nvidia < 0
        }

        private fun irisPack(): Boolean {
            //? if >= 26.4 {
            return IrisShaders.loaded()
            //?} else {
            /*return IrisShaders.buildingPipeline || IrisShaders.packInUse()
            *///?}
        }

        private fun namedBarrier(name: String): Int = if (GpuProfiler.recording) GpuProfiler.label("barrier $name") else GpuProfiler.OP_BARRIER

        private fun readOnly(layout: Int): Boolean = layout == VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL || layout == VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL

        private fun readOnlyLayout(texture: GpuTexture): Int = if (texture.format.hasColorAspect()) VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL else VK10.VK_IMAGE_LAYOUT_DEPTH_STENCIL_READ_ONLY_OPTIMAL

        @JvmStatic fun sampledLayout(encoder: VulkanCommandEncoder, texture: GpuTexture?): Int {
            val host: Any = encoder
            return if (texture != null && host is Host) host.`polydium$sampledLayout`(texture) else VK10.VK_IMAGE_LAYOUT_GENERAL
        }

        /**
         * Makes a finished pass's attachment writes visible to every later use. Nothing else is written inside a pass, since
         * copies carry their own barrier and only Iris and Vitrail bind storage resources. The source stages also wait for
         * the pass's vertex and fragment reads, so a later upload cannot overtake them.
         *
         * @return false if the pass needs the full barrier
         */
        @JvmStatic fun narrowPassEndBarrier(commandBuffer: VkCommandBuffer, stack: MemoryStack): Boolean {
            if (VITRAIL || !notNvidia() || irisPack()) {
                return false
            }
            val timed = GpuProfileFlag.ENABLED && GpuProfiler.beginFlush(commandBuffer, namedBarrier("pass end " + GpuProfiler.passName()))
            val memory = VkMemoryBarrier2.calloc(1, stack)
            attachmentWrites(memory.get(0))
            VulkanSync.pipelineBarrier(commandBuffer, VkDependencyInfo.calloc(stack).`sType$Default`().pMemoryBarriers(memory))
            if (timed)
                GpuProfiler.endFlush(commandBuffer)
            return true
        }

        private fun attachmentWrites(barrier: VkMemoryBarrier2) {
            barrier.`sType$Default`()
                .srcStageMask(if (VITRAIL) KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR else COLOR_STAGE or DEPTH_STAGES)
                .srcAccessMask(if (VITRAIL) KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR else KHRSynchronization2.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT_KHR)
                .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
                .dstAccessMask(
                    if (VITRAIL)
                        KHRSynchronization2.VK_ACCESS_2_MEMORY_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR
                    else COLOR_ACCESS or DEPTH_ACCESS or KHRSynchronization2.VK_ACCESS_2_SHADER_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_TRANSFER_READ_BIT_KHR or KHRSynchronization2.VK_ACCESS_2_TRANSFER_WRITE_BIT_KHR
                )
        }

        //? if >= 26.4 {
        @JvmStatic fun outputWidth(descriptor: RenderPassDescriptor): Int = descriptor.attachments()[0].textureView().getWidth(0)

        @JvmStatic fun outputHeight(descriptor: RenderPassDescriptor): Int = descriptor.attachments()[0].textureView().getHeight(0)
        //?} else {
        /*@JvmStatic fun outputWidth(descriptor: RenderPassDescriptor): Int {
            var width = 0
            for (color in descriptor.colorAttachments()) {
                if (color != null) {
                    width = color.textureView.getWidth(0)
                }
            }
            val depth = descriptor.depthAttachment()
            if (depth != null && descriptor.colorAttachments().isEmpty()) {
                width = depth.textureView.getWidth(0)
            }
            return width
        }

        @JvmStatic fun outputHeight(descriptor: RenderPassDescriptor): Int {
            var height = 0
            for (color in descriptor.colorAttachments()) {
                if (color != null) {
                    height = color.textureView.getHeight(0)
                }
            }
            val depth = descriptor.depthAttachment()
            if (depth != null && descriptor.colorAttachments().isEmpty()) {
                height = depth.textureView.getHeight(0)
            }
            return height
        }
        *///?}
    }
}
//?}
