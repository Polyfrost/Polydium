package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.blaze3d.opengl.GlTextureView
import org.polyfrost.polydium.client.perf.PresentThread
import org.polyfrost.polydium.client.perf.RawGl
import org.polyfrost.polydium.early.GlRedirect
import org.polyfrost.polydium.gl.GlSupport
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler
import org.polyfrost.polydium.vulkan.compat.SurfaceException
import org.polyfrost.polydium.vulkan.compat.GpuSurface
import org.polyfrost.polydium.vulkan.compat.GpuDeviceLossException
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.preprocessor.GlslPreprocessor
import com.mojang.renderpearl.api.pipeline.ShaderSource
import com.mojang.renderpearl.api.pipeline.ShaderType
import org.polyfrost.polydium.vulkan.compat.DeviceFeatures
import org.polyfrost.polydium.vulkan.compat.DeviceInfo
import org.polyfrost.polydium.vulkan.compat.DeviceLimits
import com.mojang.renderpearl.backend.api.GpuDeviceBackend
import org.polyfrost.polydium.vulkan.compat.GpuFormat
import org.polyfrost.polydium.vulkan.compat.GpuQueryPool
import org.polyfrost.polydium.vulkan.compat.GpuSurfaceBackend
import org.polyfrost.polydium.vulkan.compat.HintsAndWorkarounds
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.blaze3d.textures.TextureFormat
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import org.polyfrost.polydium.vulkan.glsl.GlslCompiler
import org.polyfrost.polydium.vulkan.glsl.IntermediaryShaderModule
import org.polyfrost.polydium.vulkan.glsl.ShaderCompileException
import com.mojang.datafixers.util.Pair
import com.mojang.logging.LogUtils
import it.unimi.dsi.fastutil.ints.IntIntPair
import java.nio.ByteBuffer
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Objects
import java.util.OptionalDouble
import java.util.function.Supplier
import java.util.regex.Pattern
//? if < 26.1 {
/*import net.minecraft.util.Mth
*///?}
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.ShaderDefines
import net.minecraft.resources.Identifier
import org.lwjgl.glfw.GLFW
import org.lwjgl.system.Platform
import org.lwjgl.util.vma.Vma
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkBufferCopy
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkPhysicalDeviceLimits
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Properties
import org.slf4j.Logger

// open so that mixins can cast to the interfaces they add
open class VulkanDevice(private val defaultShaderSource: ShaderSource, private val instance: VulkanInstance, physicalDevice: VulkanPhysicalDevice, enabledDeviceExtensions: Set<String>, private val vkDevice: VkDevice, private val vma: Long, private val checkpointExtension: CheckpointExtension) : GpuDeviceBackend {
    private val pipelineCache: MutableMap<RenderPipeline, VulkanRenderPipeline> = IdentityHashMap()
    private val depthVariantCache: MutableMap<Pair<RenderPipeline, DepthStencilState>, VulkanRenderPipeline> = HashMap()
    private val shaderCache: MutableMap<ShaderCompilationKey, IntermediaryShaderModule> = HashMap()
    private val glslCompiler = GlslCompiler()
    private val deviceInfo: DeviceInfo
    private val graphicsQueue: VulkanQueue

    @Volatile private var lost = false

    private val computeQueue: VulkanQueue
    private val transferQueue: VulkanQueue
    private val isIntegratedIntelMoltenVK: Boolean
    private val fillModeNonSolid: Boolean
    private val dynamicRendering: Boolean
    private val pushDescriptors: Boolean
    private val renderPassCache = RenderPassCache(this)
    private val commandEncoder: VulkanCommandEncoder

    init {
        this.fillModeNonSolid = physicalDevice.supportsFillModeNonSolid()
        this.dynamicRendering = enabledDeviceExtensions.contains("VK_KHR_dynamic_rendering")
        this.pushDescriptors = enabledDeviceExtensions.contains("VK_KHR_push_descriptor")
        VulkanSync.sync2 = enabledDeviceExtensions.contains("VK_KHR_synchronization2")
        val extensionNames = HashSet<String>()

        for (name in instance.getEnabledExtensions()) {
            extensionNames.add("$name (I)")
        }

        for (name in enabledDeviceExtensions) {
            extensionNames.add("$name (D)")
        }

        val limits = physicalDevice.vkPhysicalDeviceProperties().limits()
        val vk11Properties = physicalDevice.vkPhysicalDeviceVulkan11Properties()
        this.deviceInfo = DeviceInfo(
            physicalDevice.deviceName(),
            physicalDevice.vendorName(),
            physicalDevice.driverInfo(),
            true,
            "Vulkan",
            limits.timestampPeriod(),
            DeviceLimits(
                limits.maxSamplerAnisotropy().toInt(),
                limits.minUniformBufferOffsetAlignment().toInt(),
                limits.maxImageDimension2D(),
                if (vk11Properties.maxMemoryAllocationSize() < 0L) 9223372036854775807L else vk11Properties.maxMemoryAllocationSize(),
                if (physicalDevice.vkPhysicalDeviceMultiDrawPropertiesEXT().maxMultiDrawCount() < 0)
                    2147483647
                else physicalDevice.vkPhysicalDeviceMultiDrawPropertiesEXT().maxMultiDrawCount(),
                limits.maxColorAttachments()
            ),
            DeviceFeatures(true, enabledDeviceExtensions.contains("VK_EXT_multi_draw"), false, true, true, true, true),
            Collections.unmodifiableSet(extensionNames),
            HintsAndWorkarounds(false, false),
            physicalDevice.deviceType()
        )
        val graphicsQueueFamily = physicalDevice.graphicsQueueFamilyAndIndex() ?: error("The device has no graphics queue")

        val computeQueueFamily = physicalDevice.computeQueueFamilyAndIndex()
        val transferQueueFamily = physicalDevice.transferQueueFamilyAndIndex()
        this.graphicsQueue = VulkanQueue(this, graphicsQueueFamily.leftInt(), graphicsQueueFamily.rightInt())
        if (computeQueueFamily != null) {
            this.computeQueue = VulkanQueue(this, computeQueueFamily.leftInt(), computeQueueFamily.rightInt())
        } else {
            this.computeQueue = this.graphicsQueue
        }

        if (transferQueueFamily != null) {
            this.transferQueue = VulkanQueue(this, transferQueueFamily.leftInt(), transferQueueFamily.rightInt())
        } else {
            this.transferQueue = this.computeQueue
        }

        this.isIntegratedIntelMoltenVK = physicalDevice.vkPhysicalDeviceProperties().deviceType() == 1
            && physicalDevice.vkPhysicalDeviceProperties().vendorID() == 32902
            && physicalDevice.vkPhysicalDeviceDriverProperties().driverID() == 14
        VulkanActive.integrated = physicalDevice.vkPhysicalDeviceProperties().deviceType() == 1
        physicalDevice.close()
        this.commandEncoder = VulkanCommandEncoder(this)
        active = this
        VulkanActive.active = true
        GlRedirect.active = this.dynamicRendering && !PolydiumMixinPlugin.isDisabled("VulkanBackendListOpenGl")
        if (GlRedirect.active && GlRedirect.MISSED.isNotEmpty())
            LOGGER.warn("These OpenGL bindings loaded before the Vulkan backend, so mods can't use them: {}", GlRedirect.MISSED)
        RawGl.install(getVendor(), getRenderer(), getVersion(), getMaxTextureSize(), if (GlRedirect.active) GlSupport.SUPPORTED else null)
    }

    fun markLost() {
        this.lost = true
    }

    fun isLost(): Boolean = this.lost

    override fun close() {
        try {
            PresentThread.drain()
        } catch (exception: RuntimeException) {
            if (!this.lost) {
                throw exception
            }
            LOGGER.warn("Present thread failed after Vulkan device loss", exception)
        }
        this.commandEncoder.finishFinalSubmit()
        this.graphicsQueue.waitIdle()
        if (GpuProfileFlag.ENABLED)
            GpuProfiler.shutdown()
        val surface = this.surface
        if (surface != null) {
            if (this.lost) {
                surface.closeAfterDeviceLoss()
            } else {
                try {
                    surface.close()
                } catch (exception: GpuDeviceLossException) {
                    LOGGER.warn("Vulkan device lost while closing surface", exception)
                    surface.closeAfterDeviceLoss()
                }
            }
        }

        this.checkpointExtension.close()
        // must precede the encoder's destroy, which drains the destroy queue this fills
        this.clearPipelineCache()
        this.commandEncoder.destroy()
        this.renderPassCache.destroy()
        Vma.vmaDestroyAllocator(this.vma)
        VK12.vkDestroyDevice(this.vkDevice, null)
        this.instance.close()
        this.glslCompiler.close()
    }

    fun getDeviceInfo(): DeviceInfo = this.deviceInfo

    fun instance(): VulkanInstance = this.instance

    fun fillModeNonSolid(): Boolean = this.fillModeNonSolid

    fun dynamicRendering(): Boolean = this.dynamicRendering

    fun pushDescriptors(): Boolean = this.pushDescriptors

    fun renderPassCache(): RenderPassCache = this.renderPassCache

    fun vkDevice(): VkDevice = this.vkDevice

    fun graphicsQueue(): VulkanQueue = this.graphicsQueue

    fun computeQueue(): VulkanQueue = this.computeQueue

    fun transferQueue(): VulkanQueue = this.transferQueue

    fun vma(): Long = this.vma

    fun createSurface(windowHandle: Long): GpuSurfaceBackend = VulkanGpuSurface(this, windowHandle)

    override fun createCommandEncoder(): VulkanCommandEncoder = this.commandEncoder

    override fun createSampler(
        addressModeU: AddressMode,
        addressModeV: AddressMode,
        minFilter: FilterMode,
        magFilter: FilterMode,
        maxAnisotropy: Int,
        maxLod: OptionalDouble
    ): GpuSampler {
        return VulkanGpuSampler(this, addressModeU, addressModeV, minFilter, magFilter, maxAnisotropy, maxLod)
    }

    override fun createTexture(
        label: Supplier<String>?,
        usage: Int,
        format: TextureFormat,
        width: Int,
        height: Int,
        depthOrLayers: Int,
        mipLevels: Int
    ): GpuTexture {
        return VulkanGpuTexture(this, usage, if (this.isDebuggingEnabled() && label != null) label.get() else "", format, width, height, depthOrLayers, maxMipLevels(width, height, mipLevels))
    }

    override fun createTexture(
        label: String?,
        usage: Int,
        format: TextureFormat,
        width: Int,
        height: Int,
        depthOrLayers: Int,
        mipLevels: Int
    ): GpuTexture {
        return VulkanGpuTexture(this, usage, if (this.isDebuggingEnabled() && label != null) label else "", format, width, height, depthOrLayers, maxMipLevels(width, height, mipLevels))
    }

    fun createTexture(
        label: Supplier<String>?,
        usage: Int,
        format: GpuFormat,
        width: Int,
        height: Int,
        depthOrLayers: Int,
        mipLevels: Int
    ): GpuTexture {
        return VulkanGpuTexture(this, usage, if (this.isDebuggingEnabled() && label != null) label.get() else "", format, width, height, depthOrLayers, maxMipLevels(width, height, mipLevels))
    }

    override fun createTextureView(texture: GpuTexture): GpuTextureView = this.createTextureView(texture, 0, texture.mipLevels)

    override fun createTextureView(texture: GpuTexture, baseMipLevel: Int, mipLevels: Int): GpuTextureView {
        if (texture is VulkanGpuTexture) return VulkanGpuTextureView(this, texture, baseMipLevel, mipLevels)
        // raw OpenGL can replace the image of its textures, so what the view stands for is looked up at every use
        return object : GlTextureView(texture.uncheckedCast<GlTexture>(), baseMipLevel, mipLevels) {}
    }

    override fun createBuffer(label: Supplier<String>?, usage: Int, size: Long): VulkanGpuBuffer = VulkanGpuBuffer.Direct(this, label, usage, size, this.isIntegratedIntelMoltenVK)

    override fun createBuffer(label: Supplier<String>?, usage: Int, data: ByteBuffer): GpuBuffer {
        val buffer = this.createBuffer(label, usage or 8, data.remaining().toLong())
        val encoder = this.createCommandEncoder()
        val stagingBuffer = encoder.transientMemory().uploadStaging(data, 1L, 16)
        val stack = MemoryStack.stackPush()
        try {
            val regions = VkBufferCopy.calloc(1, stack).srcOffset(stagingBuffer.offset()).dstOffset(0L).size(data.remaining().toLong())
            VK12.vkCmdCopyBuffer(encoder.objectInitCommandBuffer(), stagingBuffer.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer(), buffer.vkBuffer(), regions)
        } finally {
            stack.close()
        }
        return buffer
    }

    override fun getLastDebugMessages(): List<String> = listOf()

    override fun isDebuggingEnabled(): Boolean = this.instance.debug().enabled()

    override fun precompilePipeline(pipeline: RenderPipeline, customShaderSource: ShaderSource?): CompiledRenderPipeline {
        val shaderSource = if (customShaderSource == null) this.defaultShaderSource else customShaderSource
        return this.pipelineCache.computeIfAbsent(pipeline) { _ -> this.compilePipeline(pipeline, shaderSource) }
    }

    fun getOrCompilePipeline(pipeline: RenderPipeline): VulkanRenderPipeline {
        val compiled = this.pipelineCache.computeIfAbsent(pipeline) { _ -> this.compilePipeline(pipeline, this.defaultShaderSource) }
        val depth = VulkanRenderPipeline.depthState(pipeline)
        // GL reads depth state per draw, so mods may override it while drawing (e.g. depth-tested entity outlines)
        return if (depth == compiled.depth)
            compiled
        else this.depthVariantCache.computeIfAbsent(Pair.of(pipeline, depth)) { _ -> this.compilePipeline(pipeline, this.defaultShaderSource) }
    }

    fun getOrCompileShader(
        id: Identifier, type: ShaderType, defines: ShaderDefines, shaderSource: ShaderSource
    ): IntermediaryShaderModule {
        val key = ShaderCompilationKey(id, type, defines)
        return this.shaderCache.computeIfAbsent(key) { _ -> this.compileShader(key, shaderSource) }
    }

    private fun compileShader(key: ShaderCompilationKey, shaderSource: ShaderSource): IntermediaryShaderModule {
        val source = ShineVulkan.shader(key.id, key.type, DistantHorizonsVulkan.shader(key.id, shaderSource.get(key.id, key.type)))
        if (source == null) {
            LOGGER.error("Couldn't find source for {} shader ({})", key.type, key.id)
            return IntermediaryShaderModule.INVALID
        } else {
            val sourceWithDefines = GlslPreprocessor.injectDefines(RESERVED_SAMPLER.matcher(source).replaceAll("sampler_"), key.defines)
            try {
                return this.glslCompiler.createIntermediary(key.id.toDebugFileName(), sourceWithDefines, key.type)
            } catch (var6: ShaderCompileException) {
                LOGGER.error("Couldn't compile {} shader {}: {}", *(arrayOf(key.type, key.id, var6.message)))
                return IntermediaryShaderModule.INVALID
            }
        }
    }

    private fun compilePipeline(pipeline: RenderPipeline, shaderSource: ShaderSource): VulkanRenderPipeline {
        val depth = VulkanRenderPipeline.depthState(pipeline)
        val vertexShader = this.getOrCompileShader(pipeline.vertexShader, ShaderType.VERTEX, pipeline.shaderDefines, shaderSource)
        val fragmentShader = this.getOrCompileShader(
            pipeline.fragmentShader, ShaderType.FRAGMENT, pipeline.shaderDefines, shaderSource
        )
        if (vertexShader === IntermediaryShaderModule.INVALID) {
            LOGGER.error("Couldn't compile pipeline {}: vertex shader {} was invalid", pipeline.location, pipeline.vertexShader)
            return VulkanRenderPipeline(pipeline, depth, this, 0L, 0L, VulkanBindGroupLayout.INVALID_LAYOUT, 0L, 0L)
        } else if (fragmentShader === IntermediaryShaderModule.INVALID) {
            LOGGER.error("Couldn't compile pipeline {}: fragment shader {} was invalid", pipeline.location, pipeline.fragmentShader)
            return VulkanRenderPipeline(pipeline, depth, this, 0L, 0L, VulkanBindGroupLayout.INVALID_LAYOUT, 0L, 0L)
        } else {
            try {
                val modules = this.glslCompiler.compile(this, pipeline, vertexShader, fragmentShader)
                return VulkanRenderPipeline.compile(this, modules.layout, pipeline, depth, modules.vertex, modules.fragment, modules.inputTypes)
            } catch (var6: ShaderCompileException) {
                LOGGER.error("Couldn't compile pipeline {}: {}", pipeline.location, var6.message)
                return VulkanRenderPipeline(pipeline, depth, this, 0L, 0L, VulkanBindGroupLayout.INVALID_LAYOUT, 0L, 0L)
            }
        }
    }

    override fun clearPipelineCache() {
        // the command buffer being recorded may still have these bound
        this.pipelineCache.values.forEach(this.commandEncoder::queueForDestroy)
        this.pipelineCache.clear()
        this.depthVariantCache.values.forEach(this.commandEncoder::queueForDestroy)
        this.depthVariantCache.clear()
        this.shaderCache.values.forEach(IntermediaryShaderModule::close)
        this.shaderCache.clear()
    }

    fun createTimestampQueryPool(size: Int): GpuQueryPool = VulkanQueryPool(this, size)

    fun getTimestampNow(): Long = this.commandEncoder.getTimestampNow()

    fun checkpointExtension(): CheckpointExtension = this.checkpointExtension

    private var surface: GpuSurface? = null
    private var window = 0L
    private var vsync = false
    private var surfaceNeedsReconfiguring = true
    private var surfaceIsInvalid = true
    private var wasIconified = false
    private var pendingPresent: GpuTextureView? = null
    private var frameSubmitted = false

    fun initSurface(window: Long) {
        this.window = window
        this.surface = GpuSurface(VulkanGpuSurface(this, window, true))
    }

    override fun setVsync(enabled: Boolean) {
        this.vsync = enabled
        this.surfaceNeedsReconfiguring = true
    }

    fun markSurfaceResized() {
        this.surfaceNeedsReconfiguring = true
    }

    fun presentTexture(texture: GpuTextureView) {
        if (this.commandEncoder.isInRenderPass()) {
            error("Close the existing render pass before presenting with a command encoder")
        }

        this.pendingPresent = texture
    }

    fun pendingPresent(): GpuTextureView? = this.pendingPresent

    private fun acquireAndBlit(texture: GpuTextureView) {
        val surface = this.surface ?: error("The device has no surface")
        val iconified = Minecraft.getInstance().window.isIconified
        if (iconified != this.wasIconified) {
            this.wasIconified = iconified
            this.surfaceNeedsReconfiguring = true
        }

        if ((this.surfaceNeedsReconfiguring || surface.isSuboptimal() && !this.surfaceIsInvalid) && !iconified) {
            val width = IntArray(1)
            val height = IntArray(1)
            GLFW.glfwGetFramebufferSize(this.window, width, height)
            if (width[0] == 0 || height[0] == 0) {
                return
            }

            SodiumExtraMac.reduceSwapchain(this.window, width, height)
            val config = GpuSurface.Configuration(
                width[0], height[0], GpuSurface.PresentMode.getSupportedVsyncMode(surface.supportedPresentModes(), this.vsync)
            )

            try {
                surface.configure(config)
                this.surfaceIsInvalid = false
                this.surfaceNeedsReconfiguring = false
            } catch (e: SurfaceException) {
                LOGGER.warn("Couldn't configure surface to {}: {}", config, e)
                this.surfaceIsInvalid = true
                this.surfaceNeedsReconfiguring = true
            }
        }

        if (this.surfaceIsInvalid || iconified) {
            return
        }

        try {
            surface.acquireNextTexture()
        } catch (e: SurfaceException) {
            LOGGER.warn("Couldn't acquire next surface texture with config {}: {}", surface.currentConfiguration(), e)
            this.surfaceIsInvalid = true
            this.surfaceNeedsReconfiguring = true
            return
        }

        surface.blitFromTexture(this.commandEncoder, texture)
    }

    override fun presentFrame() {
        this.commandEncoder.closeLeakedRenderPass()
        val texture = this.pendingPresent
        this.pendingPresent = null
        if (texture != null) {
            this.acquireAndBlit(texture)
        }
        this.commandEncoder.submit()
        this.frameSubmitted = true
        val surface = this.surface ?: error("The device has no surface")
        if (surface.isAcquired()) {
            surface.present()
        }
        if (Minecraft.getInstance().window.isIconified && Platform.get() == Platform.WINDOWS && GLFW.glfwGetWindowMonitor(this.window) != 0L) {
            surface.releaseSwapchain()
            this.surfaceIsInvalid = true
            this.surfaceNeedsReconfiguring = true
        }
    }

    /** Submits the frame when another mod skipped [presentFrame]. */
    fun finishFrame() {
        if (!this.frameSubmitted) {
            this.pendingPresent = null
            this.commandEncoder.closeLeakedRenderPass()
            this.commandEncoder.submit()
        }
        this.frameSubmitted = false
    }

    override fun isZZeroToOne(): Boolean = VulkanActive.zZeroToOne()

    override fun getImplementationInformation(): String = "${this.deviceInfo.name} Vulkan ${this.deviceInfo.driverInfo}, ${this.deviceInfo.vendorName}"

    override fun getVendor(): String = this.deviceInfo.vendorName

    override fun getBackendName(): String = this.deviceInfo.backendName

    override fun getVersion(): String = this.deviceInfo.driverInfo

    override fun getRenderer(): String = this.deviceInfo.name

    override fun getMaxTextureSize(): Int = this.deviceInfo.limits.maxTextureSize

    override fun getUniformOffsetAlignment(): Int = this.deviceInfo.limits.minUniformOffsetAlignment

    override fun getEnabledExtensions(): List<String> = java.util.List.copyOf(this.deviceInfo.underlyingExtensions)

    override fun getMaxSupportedAnisotropy(): Int = this.deviceInfo.limits.maxAnisotropy

    @JvmRecord private data class ShaderCompilationKey(val id: Identifier, val type: ShaderType, val defines: ShaderDefines) {
        override fun toString(): String {
            val string = "${this.id} (${this.type})"
            return if (!this.defines.isEmpty) "$string with ${this.defines}" else string
        }
    }

    private fun maxMipLevels(width: Int, height: Int, mipLevels: Int): Int {
        //? if >= 26.1 {
        return mipLevels
        //?} else {
        /*return Math.min(mipLevels, Mth.log2(Math.max(width, height)) + 1)
        *///?}
    }

    companion object {
        @JvmField var active: VulkanDevice? = null

        @JvmStatic fun current(): VulkanDevice = active ?: error("The Vulkan backend isn't running")

        private val LOGGER = LogUtils.getLogger()
        private val RESERVED_SAMPLER = Pattern.compile("\\bsampler\\b")
    }
}
