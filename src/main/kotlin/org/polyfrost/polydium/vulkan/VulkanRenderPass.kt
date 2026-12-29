package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import org.polyfrost.polydium.client.perf.ImmediateDrawRing
import org.polyfrost.polydium.gl.PendingGl
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler
import org.polyfrost.polydium.client.perf.VulkanDescriptorWrites
import org.polyfrost.polydium.client.perf.VulkanDynamicState
import org.polyfrost.polydium.vulkan.compat.RenderArea
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.shaders.UniformType
import org.polyfrost.polydium.vulkan.compat.GpuQueryPool
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.backend.api.RenderPassBackend
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import java.nio.IntBuffer
import java.nio.LongBuffer
import java.util.ArrayDeque
import java.util.Arrays
import java.util.function.BiConsumer
import java.util.function.Supplier
import net.minecraft.SharedConstants
import org.lwjgl.BufferUtils
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.EXTMultiDraw
import org.lwjgl.vulkan.KHRPushDescriptor
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkBufferViewCreateInfo
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDescriptorBufferInfo
import org.lwjgl.vulkan.VkDescriptorImageInfo
import org.lwjgl.vulkan.VkDrawIndexedIndirectCommand
import org.lwjgl.vulkan.VkDrawIndirectCommand
import org.lwjgl.vulkan.VkMultiDrawIndexedInfoEXT
import org.lwjgl.vulkan.VkMultiDrawInfoEXT
import org.lwjgl.vulkan.VkRect2D
import org.lwjgl.vulkan.VkViewport
import org.lwjgl.vulkan.VkWriteDescriptorSet
import org.lwjgl.vulkan.VkViewport.Buffer

class VulkanRenderPass(private val device: VulkanDevice, private val encoder: VulkanCommandEncoder, private var commandBuffer: VkCommandBuffer, private val checkpointStorage: CheckpointExtension.CheckpointStorage, private val renderArea: RenderArea, private val outputWidth: Int, private val outputHeight: Int, private val hasDepth: Boolean, private val label: Supplier<String>) : RenderPassBackend {
    @JvmField internal var pushedDebugGroups = 0

    @JvmField internal var pipeline: VulkanRenderPipeline? = null
    private var requestedPipeline: RenderPipeline? = null
    private var anyDescriptorDirty = false

    @JvmField internal val uniforms: HashMap<String, GpuBufferSlice>

    @JvmField internal val textures: HashMap<String, TextureViewAndSampler>
    private var uniformSlots: Array<Any?> = VulkanDynamicState.NO_SLOTS
    private var textureSlots: Array<Any?> = VulkanDynamicState.NO_SLOTS
    private val pooled: Boolean

    init {
        this.pooled = RenderSystem.isOnRenderThread()
        val pooledUniforms = if (this.pooled) FREE_UNIFORMS.pollFirst() else null
        this.uniforms = pooledUniforms ?: HashMap()
        val pooledTextures = if (this.pooled) FREE_TEXTURES.pollFirst() else null
        this.textures = pooledTextures ?: HashMap()
        if (this.pooled) {
            this.uniformSlots = acquireSlots()
            this.textureSlots = acquireSlots()
        }
        if (GpuProfileFlag.ENABLED && GpuProfiler.recording)
            GpuProfiler.pass(label)
        this.setFullViewport()
        val stack = MemoryStack.stackPush()
        try {
            setScissor(stack, this.commandBuffer, renderArea.x, renderArea.y, renderArea.width, renderArea.height)
        } finally {
            stack.close()
        }
    }

    private fun setFullViewport() {
        val stack = MemoryStack.stackPush()

        try {
            val viewport = VkViewport.calloc(1, stack)
            viewport.x(0.0F)
            viewport.y(0.0F)
            viewport.width(this.outputWidth.toFloat())
            viewport.height(this.outputHeight.toFloat())
            viewport.minDepth(0.0F)
            viewport.maxDepth(1.0F)
            VK12.vkCmdSetViewport(this.commandBuffer, 0, viewport)
        } finally {
            stack.close()
        }
    }

    private var descriptor: RenderPassDescriptor? = null

    /**
     * Has to be called once rendering has begun.
     */
    internal fun begun(descriptor: RenderPassDescriptor) {
        this.descriptor = descriptor
        val clearColor = descriptor.colorAttachments().firstOrNull()?.clearValue
        val clearDepth = descriptor.depthAttachment()?.clearValue
        if (clearColor?.isPresent == true || clearDepth?.isPresent == true) PendingGl.cleared(clearColor?.orElse(null), clearDepth?.orElse(Double.NaN) ?: Double.NaN)
        PendingGl.beginPass(descriptor.colorAttachments().firstOrNull()?.textureView, descriptor.depthAttachment()?.textureView, this.outputWidth, this.outputHeight)
    }

    /**
     * Whether raw OpenGL calls ended rendering, which starts again with the next command.
     */
    @JvmField internal var interrupted = false
    private var scissorX = renderArea.x
    private var scissorY = renderArea.y
    private var scissorWidth = renderArea.width
    private var scissorHeight = renderArea.height
    private var vertexBuffer = 0L
    private var vertexOffset = 0L
    private var indexBuffer: GpuBuffer? = null
    private var indexType = 0

    private fun commandBuffer(): VkCommandBuffer {
        if (this.interrupted) this.resume()
        return this.commandBuffer
    }

    internal fun interrupt() {
        val descriptor = this.descriptor
        if (this.interrupted || descriptor == null) return
        this.encoder.interruptRenderPass(descriptor)
        this.interrupted = true
    }

    private fun resume() {
        val descriptor = this.descriptor ?: return
        this.commandBuffer = this.encoder.continueRenderPass(descriptor)
        this.interrupted = false
        VulkanDynamicState.reset()
        this.anyDescriptorDirty = true
        this.setFullViewport()
        this.enableScissor(this.scissorX, this.scissorY, this.scissorWidth, this.scissorHeight)
        val pipeline = this.requestedPipeline
        this.requestedPipeline = null
        if (pipeline != null) this.setPipeline(pipeline)
        if (this.vertexBuffer != 0L) {
            val stack = MemoryStack.stackPush()
            try {
                VK12.vkCmdBindVertexBuffers(this.commandBuffer, 0, stack.longs(this.vertexBuffer), stack.longs(this.vertexOffset))
            } finally {
                stack.close()
            }
        }
        this.indexBuffer?.let { VK12.vkCmdBindIndexBuffer(this.commandBuffer, it.uncheckedCast<VulkanGpuBuffer>().vkBuffer(), 0L, this.indexType) }
    }

    private fun release() {
        if (!this.pooled || !RenderSystem.isOnRenderThread()) {
            return
        }
        this.uniforms.clear()
        this.textures.clear()
        if (FREE_UNIFORMS.size < POOL_LIMIT) {
            FREE_UNIFORMS.addFirst(this.uniforms)
        }
        if (FREE_TEXTURES.size < POOL_LIMIT) {
            FREE_TEXTURES.addFirst(this.textures)
        }
        releaseSlots(this.uniformSlots)
        releaseSlots(this.textureSlots)
        this.uniformSlots = VulkanDynamicState.NO_SLOTS
        this.textureSlots = VulkanDynamicState.NO_SLOTS
    }

    override fun pushDebugGroup(label: Supplier<String>) {
        this.pushedDebugGroups++
        this.device.instance().debug().beginDebugGroup(this.commandBuffer(), label)
    }

    override fun popDebugGroup() {
        if (this.pushedDebugGroups == 0) {
            error("Can't pop more debug groups than was pushed!")
        } else {
            this.pushedDebugGroups--
            this.device.instance().debug().endDebugGroup(this.commandBuffer())
        }
    }

    override fun setPipeline(pipeline: RenderPipeline) {
        if (pipeline === this.requestedPipeline) {
            return
        }
        this.requestedPipeline = null
        val previous = this.pipeline
        val compiled = this.device.getOrCompilePipeline(pipeline)
        this.pipeline = compiled
        // Matches vanilla GL: a pipeline whose shaders failed to compile (already logged by the device) skips its draws instead of crashing.
        if (compiled.isValid()) {
            if (compiled !== previous) {
                this.anyDescriptorDirty = true
            }
            if (GpuProfileFlag.ENABLED && GpuProfiler.recording)
                GpuProfiler.pipeline(pipeline) { p -> p.location.toString() }
            VK12.vkCmdBindPipeline(this.commandBuffer(), 0, if (this.hasDepth) compiled.withDepthPipeline else compiled.withoutDepthPipeline)
            this.requestedPipeline = pipeline
        }
    }

    override fun bindTexture(name: String, textureView: GpuTextureView?, sampler: GpuSampler?) {
        if (textureView != null && sampler != null) {
            val view = textureView.vulkan()
            val vulkanSampler = sampler as VulkanGpuSampler
            if (this.closed) {
                return
            }
            val bound = this.textures[name]
            if (bound == null || bound.view !== view || bound.sampler !== vulkanSampler) {
                val texture = textureViewAndSampler(view, vulkanSampler)
                this.textures.put(name, texture)
                this.textureSlots = VulkanDynamicState.setSlot(this.textureSlots, name, texture)
                this.anyDescriptorDirty = true
            }
        } else {
            require(textureView == null && sampler == null) { "A texture and its sampler must be bound together" }
            if (this.closed) {
                return
            }
            if (this.textures.remove(name) != null) {
                this.textureSlots = VulkanDynamicState.setSlot(this.textureSlots, name, null)
            }
        }
    }

    override fun setUniform(name: String, value: GpuBuffer) {
        this.setUniform(name, value.slice())
    }

    override fun setUniform(name: String, value: GpuBufferSlice) {
        if (name == "DynamicTransforms") {
            lastDynamicTransforms = value
        }
        if (this.closed) {
            return
        }
        if (!value.equals(this.uniforms.put(name, value))) {
            this.uniformSlots = VulkanDynamicState.setSlot(this.uniformSlots, name, value)
            this.anyDescriptorDirty = true
        }
    }

    override fun enableScissor(x: Int, y: Int, width: Int, height: Int) {
        this.scissorX = x
        this.scissorY = y
        this.scissorWidth = width
        this.scissorHeight = height
        val stack = MemoryStack.stackPush()

        try {
            setScissor(stack, this.commandBuffer(), x, y, width, height)
        } finally {
            stack.close()
        }
    }

    override fun disableScissor() {
        this.enableScissor(this.renderArea.x, this.renderArea.y, this.renderArea.width, this.renderArea.height)
    }

    override fun setVertexBuffer(slot: Int, vertexBuffer: GpuBuffer) {
        val buffer = vertexBuffer.uncheckedCast<VulkanGpuBuffer>().vkBuffer()
        val offset = if (ImmediateDrawRing.holds(vertexBuffer)) ImmediateDrawRing.vertexOffset() else 0L
        this.vertexBuffer = buffer
        this.vertexOffset = offset
        if (RenderSystem.isOnRenderThread()) {
            VK12.vkCmdBindVertexBuffers(this.commandBuffer(), slot, VERTEX_BUFFER.put(0, buffer), VERTEX_OFFSET.put(0, offset))
            return
        }
        val stack = MemoryStack.stackPush()

        try {
            VK12.vkCmdBindVertexBuffers(this.commandBuffer(), slot, stack.longs(buffer), stack.longs(offset))
        } finally {
            stack.close()
        }
    }

    override fun setIndexBuffer(indexBuffer: GpuBuffer, indexType: VertexFormat.IndexType) {
        val type = when (indexType) {
            VertexFormat.IndexType.SHORT -> 0
            VertexFormat.IndexType.INT -> 1
        }
        this.indexBuffer = indexBuffer
        this.indexType = type
        VK12.vkCmdBindIndexBuffer(this.commandBuffer(), indexBuffer.uncheckedCast<VulkanGpuBuffer>().vkBuffer(), 0L, type)
    }

    override fun drawIndexed(baseVertex: Int, firstIndex: Int, indexCount: Int, instanceCount: Int) {
        this.drawIndexed(indexCount, instanceCount, firstIndex, baseVertex, 0)
    }

    fun drawIndexed(indexCount: Int, instanceCount: Int, firstIndex: Int, vertexOffset: Int, firstInstance: Int) {
        val pipeline = this.pipeline
        if (pipeline != null && pipeline.isValid()) {
            this.pushDescriptors()
            if (this.anyDescriptorDirty) return
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled)
                GpuProfiler.beginDraw(this.commandBuffer, 1)
            VK12.vkCmdDrawIndexed(this.commandBuffer(), indexCount, instanceCount, firstIndex, vertexOffset, firstInstance)
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        } else if (pipeline == null) {
            error("Pipeline is missing")
        }
    }

    fun multiDrawIndexed(drawParameters: IntBuffer, instanceCount: Int, firstInstance: Int, drawCount: Int) {
        val pipeline = this.pipeline
        if (pipeline != null && pipeline.isValid()) {
            this.pushDescriptors()
            if (this.anyDescriptorDirty) return
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled)
                GpuProfiler.beginDraw(this.commandBuffer, drawCount)
            EXTMultiDraw.nvkCmdDrawMultiIndexedEXT(
                this.commandBuffer(), drawCount, MemoryUtil.memAddress(drawParameters), instanceCount, firstInstance, VkMultiDrawIndexedInfoEXT.SIZEOF, 0L
            )
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        } else if (pipeline == null) {
            error("Pipeline is missing")
        }
    }

    fun multiDrawIndexed(firstIndexOffsets: PointerBuffer, indexCounts: IntBuffer, vertexOffsets: IntBuffer, drawCount: Int) {
        throw UnsupportedOperationException("Vulkan does not support the multiDrawDirectSeparate device feature")
    }

    fun pushConstants(address: Long, size: Int) {
        val pipeline = this.pipeline
        if (pipeline == null || !pipeline.isValid()) return
        VK12.nvkCmdPushConstants(this.commandBuffer(), pipeline.pipelineLayout, VK12.VK_SHADER_STAGE_ALL, 0, size, address)
    }

    fun drawIndexedIndirect(commands: GpuBufferSlice, drawCount: Int) {
        val pipeline = this.pipeline
        if (pipeline != null && pipeline.isValid()) {
            this.pushDescriptors()
            if (this.anyDescriptorDirty) return
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled)
                GpuProfiler.beginDraw(this.commandBuffer, drawCount)
            VK12.vkCmdDrawIndexedIndirect(
                this.commandBuffer(), commands.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), commands.offset(), drawCount, VkDrawIndexedIndirectCommand.SIZEOF
            )
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        } else if (pipeline == null) {
            error("Pipeline is missing")
        }
    }

    override fun <T : Any> drawMultipleIndexed(
        draws: Collection<RenderPass.Draw<T>>,
        defaultIndexBuffer: GpuBuffer?,
        defaultIndexType: VertexFormat.IndexType?,
        dynamicUniforms: Collection<String>,
        uniformArgument: T
    ) {
        val pipeline = this.pipeline
        if (pipeline != null && !pipeline.isValid()) return
        val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
        if (profiled)
            GpuProfiler.beginDraw(this.commandBuffer, draws.size)
        multiDrawing = this
        try {
            for (draw in draws) {
                val uniformUploaderConsumer = draw.uniformUploaderConsumer()
                if (uniformUploaderConsumer != null) {
                    uniformUploaderConsumer.accept(uniformArgument) { name, value -> this.setUniform(name, value) }
                }

                // a draw without its own index buffer or type needs the default one, so the casts only skip a null check
                this.setIndexBuffer(draw.indexBuffer() ?: defaultIndexBuffer.uncheckedCast<GpuBuffer>(), draw.indexType() ?: defaultIndexType.uncheckedCast<VertexFormat.IndexType>())
                this.setVertexBuffer(draw.slot(), draw.vertexBuffer())
                //? if >= 26.1 {
                this.drawIndexed(draw.indexCount(), 1, draw.firstIndex(), draw.baseVertex(), 0)
                //?} else {
                /*this.drawIndexed(draw.indexCount(), 1, draw.firstIndex(), 0, 0)
                *///?}
            }
        } finally {
            multiDrawing = null
            val views = this.multiDrawViews
            if (views != null) {
                for (i in 0 until views.size) views[i].close()
                views.clear()
            }
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        }
    }

    private var multiDrawViews: ArrayList<GpuTextureView>? = null

    fun rebindSampler0(texture: GpuTexture) {
        val bound = this.textures["Sampler0"]
        if (bound == null) return
        val view = this.device.createTextureView(texture)
        var views = this.multiDrawViews
        if (views == null) {
            views = ArrayList()
            this.multiDrawViews = views
        }
        views.add(view)
        this.bindTexture("Sampler0", view, bound.sampler)
    }

    override fun draw(firstVertex: Int, vertexCount: Int) {
        val scissor = VulkanActive.postPassScissor
        if (scissor != null) {
            this.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height())
        }

        this.draw(vertexCount, 1, firstVertex, 0)
    }

    fun draw(vertexCount: Int, instanceCount: Int, firstVertex: Int, firstInstance: Int) {
        val pipeline = this.pipeline
        if (pipeline != null && pipeline.isValid()) {
            this.pushDescriptors()
            if (this.anyDescriptorDirty) return
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled)
                GpuProfiler.beginDraw(this.commandBuffer, 1)
            VK12.vkCmdDraw(this.commandBuffer(), vertexCount, instanceCount, firstVertex, firstInstance)
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        }
    }

    fun multiDraw(drawParameters: IntBuffer, instanceCount: Int, firstInstance: Int, drawCount: Int) {
        val pipeline = this.pipeline
        if (pipeline != null && pipeline.isValid()) {
            this.pushDescriptors()
            if (this.anyDescriptorDirty) return
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled)
                GpuProfiler.beginDraw(this.commandBuffer, drawCount)
            EXTMultiDraw.nvkCmdDrawMultiEXT(
                this.commandBuffer(), drawCount, MemoryUtil.memAddress(drawParameters), instanceCount, firstInstance, VkMultiDrawInfoEXT.SIZEOF
            )
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        } else if (pipeline == null) {
            error("Pipeline is missing")
        }
    }

    fun multiDraw(firstVertices: IntBuffer, vertexCounts: IntBuffer, drawCount: Int) {
        throw UnsupportedOperationException("Vulkan does not support the multiDrawDirectSeparate device feature")
    }

    fun drawIndirect(commands: GpuBufferSlice, drawCount: Int) {
        val pipeline = this.pipeline
        if (pipeline != null && pipeline.isValid()) {
            this.pushDescriptors()
            if (this.anyDescriptorDirty) return
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled)
                GpuProfiler.beginDraw(this.commandBuffer, drawCount)
            VK12.vkCmdDrawIndirect(this.commandBuffer(), commands.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), commands.offset(), drawCount, VkDrawIndirectCommand.SIZEOF)
            if (profiled)
                GpuProfiler.end(this.commandBuffer)
        } else if (pipeline == null) {
            error("Pipeline is missing")
        }
    }

    @Suppress("ThrowsCount") // each way the shader and the pass can disagree gets its own message
    // leaves anyDescriptorDirty set when a sampled texture view was closed; callers must then skip the draw
    private fun pushDescriptors() {
        if (this.interrupted) this.resume()
        if (this.anyDescriptorDirty) {
            // every caller has checked that a pipeline is set
            val pipeline = this.pipeline.uncheckedCast<VulkanRenderPipeline>()
            if (VALIDATION) {
                for (uniform in pipeline.info.uniforms) {
                    val value = this.uniforms[uniform.name()]
                    if (value == null) {
                        error("Missing uniform ${uniform.name()} (should be ${uniform.type()})")
                    }

                    if (uniform.type() == UniformType.UNIFORM_BUFFER) {
                        if (value.buffer().isClosed) {
                            error("Uniform buffer ${uniform.name()} is already closed")
                        }

                        if ((value.buffer().usage() and 128) == 0) {
                            error("Uniform buffer ${uniform.name()} must have GpuBuffer.USAGE_UNIFORM")
                        }
                    }

                    if (uniform.type() == UniformType.TEXEL_BUFFER) {
                        if (value.offset() != 0L || value.length() != value.buffer().size()) {
                            error("Uniform texel buffers do not support a slice of a buffer, must be entire buffer")
                        }

                        if ((value.buffer().usage() and 256) == 0) {
                            error("Uniform texel buffer ${uniform.name()} must have GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER")
                        }

                        if (uniform.textureFormat() == null) {
                            error("Invalid uniform texel buffer ${uniform.name()} (missing a texture format)")
                        }
                    }
                }
            }

            val layout = pipeline.layout
            val stack = MemoryStack.stackPush()
            try {
                val writes = VkWriteDescriptorSet.calloc(layout.entries.size, stack)

                for (i in 0 until layout.entries.size) {
                    val entry = layout.entries[i]
                    val set = (writes.get()).`sType$Default`()
                    set.dstBinding(i)
                    set.dstArrayElement(0)
                    set.descriptorCount(1)
                    if (entry.type == VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER) {
                        var buffer: GpuBufferSlice? = this.uniforms[entry.name]
                        // OpenGL leaves the previous draw's transforms bound, which some mods (e.g. Teamviewer) rely on by never setting their own
                        if (buffer == null && entry.name == "DynamicTransforms") {
                            val last = lastDynamicTransforms
                            if (last != null && !last.buffer().isClosed) {
                                buffer = last
                            }
                        }

                        if (buffer == null) {
                            buffer = builtInUniform(entry.name)
                        }

                        if (buffer == null && !this.uniforms.isEmpty() && pipeline.info.uniforms.stream().noneMatch { u -> u.name() == entry.name }) {
                            buffer = this.uniforms.values.iterator().next()
                        }

                        if (buffer == null) {
                            error("Missing uniform ${entry.name} (should be ${entry.type})")
                        }

                        val bufferInfo = VkDescriptorBufferInfo.calloc(1, stack)
                        bufferInfo.buffer(buffer.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer())
                        bufferInfo.offset(buffer.offset())
                        bufferInfo.range(buffer.length())
                        set.descriptorType(6)
                        set.pBufferInfo(bufferInfo)
                    } else if (entry.type == VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE) {
                        var valuex: TextureViewAndSampler? = this.textures[entry.name]
                        // OpenGL silently tolerates unbound samplers, so mods may omit some (e.g. a lightmap the fragment shader never reads)
                        if (valuex == null && !this.textures.isEmpty()) {
                            valuex = this.textures.values.iterator().next()
                        }

                        if (valuex == null) {
                            error("Missing sampler ${entry.name}")
                        }

                        // leaving the descriptors dirty skips the draw; forget the cached set so the next draw is checked again
                        if (VulkanDescriptorWrites.closed(valuex.view)) {
                            VulkanDynamicState.forgetDescriptors()
                            return
                        }

                        val imageInfo = VkDescriptorImageInfo.calloc(1, stack)
                        imageInfo.sampler(valuex.sampler.vkSampler())
                        imageInfo.imageView(valuex.view.vkImageView())
                        imageInfo.imageLayout(1)
                        set.descriptorType(1)
                        set.pImageInfo(imageInfo)
                    } else if (entry.type == VulkanBindGroupLayout.VulkanBindGroupEntryType.TEXEL_BUFFER) {
                        val valuex = this.uniforms[entry.name]
                        if (valuex == null) {
                            error("Missing uniform ${entry.name} (should be ${entry.type})")
                        }

                        val format = entry.texelBufferFormat ?: error("Texel buffer ${entry.name} has no format")
                        val bufferViewPtr = stack.callocLong(1)
                        val var9 = stack.push()

                        try {
                            val viewCreateInfo = VkBufferViewCreateInfo.calloc(stack).`sType$Default`()
                            viewCreateInfo.buffer(valuex.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer())
                            viewCreateInfo.offset(valuex.offset())
                            viewCreateInfo.range(valuex.length())
                            viewCreateInfo.format(VulkanConst.toVk(format))
                            VulkanUtils.crashIfFailure(
                                this.device,
                                VK12.vkCreateBufferView(this.device.vkDevice(), viewCreateInfo, null, bufferViewPtr),
                                "Couldn't create buffer view for texel buffer"
                            )
                            val bufferViewHandle = bufferViewPtr.get(0)
                            this.encoder.queueForDestroy { VK12.vkDestroyBufferView(this.device.vkDevice(), bufferViewHandle, null) }
                        } finally {
                            var9.close()
                        }

                        set.descriptorType(4)
                        set.pTexelBufferView(bufferViewPtr)
                    }
                }

                writes.flip()
                if (this.device.pushDescriptors()) {
                    KHRPushDescriptor.vkCmdPushDescriptorSetKHR(this.commandBuffer(), 0, pipeline.pipelineLayout, 0, writes)
                } else {
                    // without VK_KHR_push_descriptor, write a fresh set from the encoder's per-submit pool and bind it
                    val descriptorSet = this.encoder.allocateDescriptorSet(layout.handle)
                    for (i in 0 until writes.limit()) {
                        writes.get(i).dstSet(descriptorSet)
                    }
                    VK12.vkUpdateDescriptorSets(this.device.vkDevice(), writes, null)
                    VK12.vkCmdBindDescriptorSets(this.commandBuffer(), 0, pipeline.pipelineLayout, 0, stack.longs(descriptorSet), null)
                }
            } finally {
                stack.close()
            }

            this.anyDescriptorDirty = false
        }
    }

    fun writeTimestamp(pool: GpuQueryPool, index: Int) {
        val queryPool = pool.uncheckedCast<VulkanQueryPool>().vkQueryPool()
        VK12.vkResetQueryPool(this.device.vkDevice(), queryPool, index, 1)
        VulkanSync.writeTimestamp(this.commandBuffer(), 65536L, queryPool, index)
    }

    private var closed = false

    override fun close() {
        if (!this.closed) {
            this.closed = true
            this.encoder.submitRenderPass()
            this.release()
            PendingGl.afterPass(this.outputWidth, this.outputHeight)
        }
    }

    override fun isClosed(): Boolean = this.closed

    fun getLabel(): Supplier<String> = this.label

    class TextureViewAndSampler(@JvmField val view: VulkanGpuTextureView, @JvmField val sampler: VulkanGpuSampler)

    private fun setScissor(stack: MemoryStack, commandBuffer: VkCommandBuffer, initialX: Int, initialY: Int, initialWidth: Int, initialHeight: Int) {
        var x = initialX
        var y = initialY
        var width = initialWidth
        var height = initialHeight
        if (x < 0) {
            width = Math.max(0, width + x)
            x = 0
        }
        if (y < 0) {
            height = Math.max(0, height + y)
            y = 0
        }
        val scissor = VkRect2D.calloc(1, stack)
        scissor.offset().set(x, y)
        scissor.extent().set(width, height)
        VK12.vkCmdSetScissor(commandBuffer, 0, scissor)
    }

    private fun acquireSlots(): Array<Any?> {
        return FREE_SLOTS.pollFirst() ?: VulkanDynamicState.NO_SLOTS
    }

    private fun releaseSlots(slots: Array<Any?>) {
        if (slots !== VulkanDynamicState.NO_SLOTS && FREE_SLOTS.size < POOL_LIMIT * 2) {
            Arrays.fill(slots, null)
            FREE_SLOTS.addFirst(slots)
        }
    }

    private fun textureViewAndSampler(view: VulkanGpuTextureView, sampler: VulkanGpuSampler): TextureViewAndSampler {
        val index = (System.identityHashCode(view) * 31 + System.identityHashCode(sampler)) and (TEXTURE_CACHE.size - 1)
        val cached = TEXTURE_CACHE[index]
        if (cached != null && cached.view === view && cached.sampler === sampler) {
            return cached
        }
        val created = TextureViewAndSampler(view, sampler)
        TEXTURE_CACHE[index] = created
        return created
    }

    private fun builtInUniform(name: String): GpuBufferSlice? {
        return when (name) {
            "Projection" -> RenderSystem.getProjectionMatrixBuffer()
            "Fog" -> RenderSystem.getShaderFog()
            "Lighting" -> RenderSystem.getShaderLights()
            "Globals" -> RenderSystem.getGlobalSettingsUniform()?.slice()
            else -> null
        }
    }

    companion object {
        @JvmField val VALIDATION: Boolean = SharedConstants.IS_RUNNING_IN_IDE
        private var lastDynamicTransforms: GpuBufferSlice? = null
        private const val POOL_LIMIT = 8
        private val FREE_UNIFORMS = ArrayDeque<HashMap<String, GpuBufferSlice>>()
        private val FREE_TEXTURES = ArrayDeque<HashMap<String, TextureViewAndSampler>>()
        private val FREE_SLOTS = ArrayDeque<Array<Any?>>()
        private val TEXTURE_CACHE = arrayOfNulls<TextureViewAndSampler>(64)
        private val VERTEX_BUFFER = BufferUtils.createLongBuffer(1)
        private val VERTEX_OFFSET = BufferUtils.createLongBuffer(1)

        @JvmField var multiDrawing: VulkanRenderPass? = null
    }
}
