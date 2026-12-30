package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.blaze3d.systems.CommandEncoderBackend
import org.polyfrost.polydium.vulkan.compat.GpuSurface
import org.polyfrost.polydium.vulkan.compat.GpuSurfaceBackend
import org.polyfrost.polydium.vulkan.compat.SurfaceException
import org.polyfrost.polydium.client.perf.VulkanDeferral
import com.mojang.logging.LogUtils
import com.mojang.renderpearl.api.pipeline.ShaderType
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.minecraft.client.Minecraft
import org.polyfrost.polydium.client.perf.PresentDraw
import org.polyfrost.polydium.client.perf.VulkanHooks
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.compat.CwbBorderlessPresent
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import org.polyfrost.polydium.vulkan.glsl.ShaderCompileException
import it.unimi.dsi.fastutil.longs.LongArrayList
import it.unimi.dsi.fastutil.longs.LongArrays
import it.unimi.dsi.fastutil.longs.LongList
import java.nio.IntBuffer
import java.nio.LongBuffer
import java.util.Collections
import java.util.EnumSet
import java.util.Locale
import org.lwjgl.glfw.GLFWVulkan
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.KHRSurface
import org.lwjgl.vulkan.KHRSwapchain
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDependencyInfo
import org.lwjgl.vulkan.VkExtent2D
import org.lwjgl.vulkan.VkImageBlit
import org.lwjgl.vulkan.VkImageMemoryBarrier2
import org.lwjgl.vulkan.VkImageSubresourceLayers
import org.lwjgl.vulkan.VkImageSubresourceRange
import org.lwjgl.vulkan.VkImageViewCreateInfo
import org.lwjgl.vulkan.VkMemoryBarrier2
import org.lwjgl.vulkan.VkOffset3D
import org.lwjgl.vulkan.VkPresentInfoKHR
import org.lwjgl.vulkan.VkQueue
import org.lwjgl.vulkan.VkSemaphoreCreateInfo
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR
import org.lwjgl.vulkan.VkSurfaceFormatKHR
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR
import org.lwjgl.vulkan.VkSurfaceFormatKHR.Buffer

class VulkanGpuSurface : GpuSurfaceBackend {
    private val device: VulkanDevice
    private val presentQueue: VkQueue
    private val surface: Long
    private val swapchainImageFormat: Int
    private var swapchain = 0L
    private var swapchainWidth = 0
    private var swapchainHeight = 0
    private val swapchainImages: LongList = LongArrayList()
    private val swapchainImageViews: LongList = LongArrayList()
    private var presentDraw: PresentDraw? = null
    private var presentDrawFailed = false
    private val acquireSemaphores = LongArray(VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT)
    private var currentAcquireSemaphore = 0
    private var presentSemaphores = LongArrays.EMPTY_ARRAY
    private var currentImageIndex = -1
    private var eatenException: SurfaceException? = null
    private var swapchainSuboptimal = false
    private var swapchainOutOfDate = false
    private val supportedPresentModes: Set<GpuSurface.PresentMode>
    private val windowHandle: Long
    private val primary: Boolean
    private var directPresenter: SlipstreamMac.Presenter? = null
    private var directPresenterFailed = false

    constructor(device: VulkanDevice, windowHandle: Long) : this(device, windowHandle, false)

    /**
     * @param primary whether this is the game window's surface, the only one Slipstream may present for
     */
    constructor(device: VulkanDevice, windowHandle: Long, primary: Boolean) {
        this.device = device
        this.windowHandle = windowHandle
        this.primary = primary
        this.presentQueue = device.graphicsQueue().vkQueue
        val stack = MemoryStack.stackPush()

        try {
            val handlePtr = stack.longs(0L)
            VulkanUtils.crashIfFailure(
                device,
                GLFWVulkan.glfwCreateWindowSurface(device.vkDevice().physicalDevice.instance, windowHandle, null, handlePtr),
                "Failed to create window surface"
            )
            this.surface = handlePtr.get(0)
            val countPtr = stack.callocInt(1)
            VulkanUtils.crashIfFailure(
                device,
                KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(device.vkDevice().physicalDevice, this.surface, countPtr, null),
                "Failed to enumerate surface present modes"
            )
            val presentModeCount = countPtr.get(0)
            val presentModes = stack.callocInt(presentModeCount)
            VulkanUtils.crashIfFailure(
                device,
                KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(device.vkDevice().physicalDevice, this.surface, countPtr, presentModes),
                "Failed to enumerate surface present modes"
            )
            this.supportedPresentModes = Collections.unmodifiableSet(this.convertPresentModes(presentModes))
            val formatCount = stack.callocInt(1)
            KHRSurface.vkGetPhysicalDeviceSurfaceFormatsKHR(device.vkDevice().physicalDevice, this.surface, formatCount, null)
            val formatsBuffer = VkSurfaceFormatKHR.calloc(formatCount.get(0))
            KHRSurface.vkGetPhysicalDeviceSurfaceFormatsKHR(device.vkDevice().physicalDevice, this.surface, formatCount, formatsBuffer)
            this.swapchainImageFormat = this.pickSwapchainSurfaceFormat(formatsBuffer).format()
            MemoryUtil.memFree(formatsBuffer)
            val semaphoreCreateInfo = VkSemaphoreCreateInfo.calloc(stack).`sType$Default`()
            val semaphoreHandlePtr = stack.callocLong(1)

            for (i in this.acquireSemaphores.indices) {
                VulkanUtils.crashIfFailure(
                    device, VK12.vkCreateSemaphore(device.vkDevice(), semaphoreCreateInfo, null, semaphoreHandlePtr), "Failed to create VkSemaphore(binary)"
                )
                this.acquireSemaphores[i] = semaphoreHandlePtr.get(0)
            }
        } finally {
            stack.close()
        }
    }

    private fun convertPresentModes(presentModes: IntBuffer): Set<GpuSurface.PresentMode> {
        val result = EnumSet.noneOf(GpuSurface.PresentMode::class.java)

        for (i in 0 until presentModes.limit()) {
            val mode = presentModes.get(i)
            when (mode) {
                0 -> {
                    result.add(GpuSurface.PresentMode.IMMEDIATE)
                }

                1 -> {
                    result.add(GpuSurface.PresentMode.MAILBOX)
                }

                2 -> {
                    result.add(GpuSurface.PresentMode.FIFO)
                }

                3 -> {
                    result.add(GpuSurface.PresentMode.FIFO_RELAXED)
                }

                else -> {}
            }
        }

        return result
    }

    override fun supportedPresentModes(): Collection<GpuSurface.PresentMode> = this.supportedPresentModes

    fun pickSwapchainSurfaceFormat(formats: Buffer): VkSurfaceFormatKHR {
        for (format in formats) {
            if (format.colorSpace() == 0 && (format.format() == 37 || format.format() == 44)) {
                return format
            }
        }

        error("Could not find compatible swapchain format")
    }

    override fun close() {
        this.destroySwapchain()
        this.presentDraw?.close()
        this.presentDraw = null

        for (i in this.acquireSemaphores.indices) {
            VK12.vkDestroySemaphore(this.device.vkDevice(), this.acquireSemaphores[i], null)
        }

        KHRSurface.vkDestroySurfaceKHR(this.device.instance().vkInstance(), this.surface, null)
    }

    private fun destroySwapchain() {
        this.closeDirectPresenter()
        if (this.swapchain != 0L) {
            this.device.graphicsQueue().waitIdle()
            VulkanHooks.beforeDestroySwapchain(this.device.vkDevice(), this.swapchain)
            this.presentDraw?.releaseTargets()
            this.destroySwapchainImageViews()
            KHRSwapchain.vkDestroySwapchainKHR(this.device.vkDevice(), this.swapchain, null)

            for (i in this.presentSemaphores.indices) {
                VK12.vkDestroySemaphore(this.device.vkDevice(), this.presentSemaphores[i], null)
            }

            this.presentSemaphores = LongArrays.EMPTY_ARRAY
            this.swapchain = 0L
        }
    }

    override fun releaseSwapchain() {
        this.destroySwapchain()
        this.swapchainSuboptimal = true
        this.swapchainOutOfDate = true
    }

    override fun configure(config: GpuSurface.Configuration) {
        this.destroySwapchain()

        try {
            val stack = MemoryStack.stackPush()

            try {
                val surfaceCapabilities = VkSurfaceCapabilitiesKHR.calloc(stack)
                throwIfFailure(
                    KHRSurface.vkGetPhysicalDeviceSurfaceCapabilitiesKHR(this.device.vkDevice().physicalDevice, this.surface, surfaceCapabilities),
                    "Failed to get surface capabilities"
                )
                val minExtent = surfaceCapabilities.minImageExtent()
                val maxExtent = surfaceCapabilities.maxImageExtent()
                if (config.width < minExtent.width()
                    || maxExtent.width() < config.width
                    || config.height < minExtent.height()
                    || maxExtent.height() < config.height) {
                    throw SurfaceException(
                        String.format(Locale.ROOT, "Requested swapchain extent (%d x %d) not within allowed extent: min(%d x %d) max(%d x %d)", config.width, config.height, minExtent.width(), minExtent.height(), maxExtent.width(), maxExtent.height())
                    )
                }

                val swapchainCreateInfo = VkSwapchainCreateInfoKHR.calloc(stack).`sType$Default`()
                swapchainCreateInfo.surface(this.surface)
                val currentPresentMode = VulkanConst.toVk(config.presentMode)
                swapchainCreateInfo.minImageCount(Math.max(3, surfaceCapabilities.minImageCount()))
                swapchainCreateInfo.imageFormat(this.swapchainImageFormat)
                swapchainCreateInfo.imageColorSpace(0)
                swapchainCreateInfo.imageExtent(VkExtent2D.calloc(stack).set(config.width, config.height))
                swapchainCreateInfo.imageArrayLayers(1)
                val drawUsage = if (PresentDraw.beatsBlit(this.device.vkDevice().physicalDevice)) VK12.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT else 0
                val imageUsage = VK12.VK_IMAGE_USAGE_TRANSFER_DST_BIT or (surfaceCapabilities.supportedUsageFlags() and drawUsage)
                swapchainCreateInfo.imageUsage(imageUsage)
                swapchainCreateInfo.imageSharingMode(0)
                swapchainCreateInfo.preTransform(surfaceCapabilities.currentTransform())
                swapchainCreateInfo.compositeAlpha(1)
                swapchainCreateInfo.presentMode(currentPresentMode)
                swapchainCreateInfo.clipped(true)
                CwbBorderlessPresent.chainSwapchain(swapchainCreateInfo)
                val swapchainPtr = stack.callocLong(1)
                VulkanHooks.beforeCreateSwapchain(this.device.vkDevice(), swapchainCreateInfo, stack)
                throwIfFailure(KHRSwapchain.vkCreateSwapchainKHR(this.device.vkDevice(), swapchainCreateInfo, null, swapchainPtr), "Failed to create Swapchain")
                this.swapchain = swapchainPtr.get(0)
                VulkanHooks.afterCreateSwapchain(this.device.vkDevice(), this.swapchain, stack)
                val imageCountPtr = stack.callocInt(1)
                throwIfFailure(KHRSwapchain.vkGetSwapchainImagesKHR(this.device.vkDevice(), this.swapchain, imageCountPtr, null), "Failed to get swapchain image count")
                val swapchainImageCount = imageCountPtr.get(0)
                val swapchainImagesPtr = stack.callocLong(swapchainImageCount)
                throwIfFailure(
                    KHRSwapchain.vkGetSwapchainImagesKHR(this.device.vkDevice(), this.swapchain, imageCountPtr, swapchainImagesPtr), "Failed to get swapchain images"
                )
                this.swapchainImages.clear()

                for (i in 0 until swapchainImageCount) {
                    this.swapchainImages.add(swapchainImagesPtr.get(i))
                }

                if ((imageUsage and VK12.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT) != 0) {
                    this.createSwapchainImageViews(stack)
                }

                this.presentSemaphores = LongArray(swapchainImageCount)
                val semaphoreCreateInfo = VkSemaphoreCreateInfo.calloc(stack).`sType$Default`()
                val semaphoreHandlePtr = stack.callocLong(1)

                for (i in this.presentSemaphores.indices) {
                    throwIfFailure(VK12.vkCreateSemaphore(this.device.vkDevice(), semaphoreCreateInfo, null, semaphoreHandlePtr), "Failed to create VkSemaphore(binary)")
                    this.presentSemaphores[i] = semaphoreHandlePtr.get(0)
                }

                this.swapchainSuboptimal = false
                this.swapchainOutOfDate = false
                this.swapchainWidth = config.width
                this.swapchainHeight = config.height
            } finally {
                stack.close()
            }
        } catch (var18: SurfaceException) {
            this.swapchainSuboptimal = true
            this.swapchainOutOfDate = true
            throw var18
        }
    }

    private fun createSwapchainImageViews(stack: MemoryStack) {
        val viewInfo = VkImageViewCreateInfo.calloc(stack).`sType$Default`().viewType(VK12.VK_IMAGE_VIEW_TYPE_2D).format(this.swapchainImageFormat)
        setColorRange(viewInfo.subresourceRange())
        val viewPtr = stack.callocLong(1)
        for (i in this.swapchainImages.indices) {
            viewInfo.image(this.swapchainImages.getLong(i))
            val result = VK12.vkCreateImageView(this.device.vkDevice(), viewInfo, null, viewPtr)
            if (result < 0) {
                LOGGER.warn("Failed to create swapchain image view ({}), presenting with blit", VulkanUtils.resultToString(result))
                this.destroySwapchainImageViews()
                return
            }

            this.swapchainImageViews.add(viewPtr.get(0))
        }
    }

    private fun destroySwapchainImageViews() {
        for (i in this.swapchainImageViews.indices) {
            VK12.vkDestroyImageView(this.device.vkDevice(), this.swapchainImageViews.getLong(i), null)
        }

        this.swapchainImageViews.clear()
    }

    private fun usablePresentDraw(textureView: GpuTextureView): PresentDraw? {
        if (this.presentDrawFailed
            || this.swapchainImageViews.size != this.swapchainImages.size
            || textureView !is VulkanGpuTextureView
            || (textureView.texture().usage() and GpuTexture.USAGE_TEXTURE_BINDING) == 0
            || textureView.getWidth(0) != this.swapchainWidth
            || textureView.getHeight(0) != this.swapchainHeight) {
            return null
        }

        val draw = this.presentDraw ?: this.createPresentDraw() ?: return null
        return draw.takeIf { it.prepare(this.swapchainImageViews.getLong(this.currentImageIndex), this.swapchainWidth, this.swapchainHeight) }
    }

    private fun createPresentDraw(): PresentDraw? {
        try {
            val draw = PresentDraw(
                this.device.vkDevice(),
                this.swapchainImageFormat,
                this.device.dynamicRendering(),
                VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT,
                this::presentShaderModule
            )
            this.presentDraw = draw
            return draw
        } catch (e: RuntimeException) {
            LOGGER.warn("Falling back to blit for present", e)
            this.presentDrawFailed = true
            return null
        }
    }

    private fun presentShaderModule(name: String, source: String, vertex: Boolean): Long {
        try {
            this.device.glslCompiler().createIntermediary(name, source, if (vertex) ShaderType.VERTEX else ShaderType.FRAGMENT).use {
                return PresentDraw.shaderModule(this.device.vkDevice(), checkNotNull(it.spirv) { "No SPIR-V for $name" }, name)
            }
        } catch (e: ShaderCompileException) {
            throw IllegalStateException("Couldn't compile $name", e)
        }
    }

    override fun isSuboptimal(): Boolean = this.swapchainSuboptimal

    private fun closeDirectPresenter() {
        val presenter = this.directPresenter
        if (presenter != null) {
            presenter.close()
            this.directPresenter = null
            this.currentImageIndex = -1
        }
    }

    /**
     * With vsync off on macOS, present through Slipstream's IOSurfaces instead of the MoltenVK swapchain, so
     * frame submissions stop waiting on CAMetalLayer drawables. Returns true if this frame uses the presenter.
     */
    private fun acquireDirect(): Boolean {
        if (!this.primary || this.directPresenterFailed || !SlipstreamMac.available()) {
            return false
        }

        val minecraft = Minecraft.getInstance()
        if (minecraft.options.enableVsync().get() || minecraft.window.isIconified) {
            this.closeDirectPresenter()
            return false
        }

        if (this.directPresenter == null) {
            this.directPresenter = SlipstreamMac.create(this.device.vkDevice(), this.windowHandle, this.swapchainWidth, this.swapchainHeight, this.swapchainImageFormat)
            this.directPresenterFailed = this.directPresenter == null
            if (this.directPresenter == null) {
                return false
            }
        }

        this.currentImageIndex = 0
        return true
    }

    override fun acquireNextTexture() {
        if (this.acquireDirect()) {
            return
        }

        val toThrow = this.eatenException
        if (toThrow != null) {
            this.eatenException = null
            throw SurfaceException(toThrow)
        } else if (this.swapchainOutOfDate) {
            error("Attempt to use out of date swapchain")
        } else {
            val stack = MemoryStack.stackPush()

            try {
                val frameIndexPtr = stack.callocInt(1)
                frameIndexPtr.put(0, -1)
                this.currentAcquireSemaphore++
                this.currentAcquireSemaphore = this.currentAcquireSemaphore % this.acquireSemaphores.size
                val acquireSemaphore = this.acquireSemaphores[this.currentAcquireSemaphore]
                val acquireStart = if (GpuProfileFlag.ENABLED) GpuProfiler.presentStart() else 0L
                val result = KHRSwapchain.vkAcquireNextImageKHR(this.device.vkDevice(), this.swapchain, 5000000000L, acquireSemaphore, 0L, frameIndexPtr)
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.presentWait(acquireStart, false)
                if (result == 2) {
                    val checkpoints = this.device.checkpointExtension().retrieveCheckpoints(false)
                    error("GPU timeout attempting to acquire next frame: ${VulkanUtils.formatCheckpoints(checkpoints)}")
                }

                this.currentImageIndex = frameIndexPtr.get(0)
                if (result == -1000001004) {
                    this.swapchainSuboptimal = true
                    this.swapchainOutOfDate = true
                    throw SurfaceException("Failed to acquire image, swapchain out of date")
                }

                if (result == 1000001003) {
                    this.swapchainSuboptimal = true
                } else {
                    VulkanUtils.crashIfFailure(this.device, result, "Failed to acquire image")
                }
            } finally {
                stack.close()
            }
        }
    }

    override fun blitFromTexture(commandEncoder: CommandEncoderBackend, textureView: GpuTextureView) {
        if (commandEncoder is VulkanDeferral.Host) {
            commandEncoder.`polydium$general`(textureView.texture())
        }
        if (this.swapchainOutOfDate) {
            error("Attempt to use out of date swapchain")
        } else {
            assert(this.currentImageIndex != -1)

            val direct = this.directPresenter
            if (direct != null && !direct.acquire()) {
                // every IOSurface is still queued on the GPU; drop this frame's blit instead of stalling
                return
            }

            val vulkanCommandEncoder = commandEncoder.uncheckedCast<VulkanCommandEncoder>()
            val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
            if (profiled) {
                vulkanCommandEncoder.endCommandBuffer()
            }
            val blitCommandBuffer = vulkanCommandEncoder.allocateAndBeginTransientCommandBuffer()
            if (profiled) {
                GpuProfiler.beginOp(blitCommandBuffer, GpuProfiler.OP_PRESENT)
            }
            val swapchainImage = if (direct != null) direct.image() else this.swapchainImages.getLong(this.currentImageIndex)
            val draw = if (direct == null) this.usablePresentDraw(textureView) else null
            if (draw != null) {
                draw.record(
                    blitCommandBuffer,
                    swapchainImage,
                    textureView.uncheckedCast<VulkanGpuTextureView>().vkImageView(),
                    this.swapchainImageViews.getLong(this.currentImageIndex),
                    this.swapchainWidth,
                    this.swapchainHeight
                )
            } else {
                recordAcquireBarrier(blitCommandBuffer, swapchainImage)
                this.recordBlit(blitCommandBuffer, textureView, swapchainImage)
                recordPresentBarrier(blitCommandBuffer, swapchainImage, direct != null)
            }

            if (profiled) {
                GpuProfiler.end(blitCommandBuffer)
            }

            VulkanUtils.crashIfFailure(this.device, VK12.vkEndCommandBuffer(blitCommandBuffer), "Failed to end VkCommandBuffer")
            if (direct != null) {
                vulkanCommandEncoder.execute(blitCommandBuffer)
                vulkanCommandEncoder.signalSemaphore(direct.semaphore(), direct.submitted(), 65536L)
                return
            }

            vulkanCommandEncoder.waitSemaphore(this.acquireSemaphores[this.currentAcquireSemaphore], 0L, 65536L)
            vulkanCommandEncoder.execute(blitCommandBuffer)
            vulkanCommandEncoder.signalSemaphore(this.presentSemaphores[this.currentImageIndex], 0L, if (draw != null) 65536L else 4096L)
        }
    }

    private fun recordBlit(commandBuffer: VkCommandBuffer, textureView: GpuTextureView, swapchainImage: Long) {
        val stack = MemoryStack.stackPush()
        try {
            val copyWidth = Math.min(this.swapchainWidth, textureView.getWidth(0))
            val copyHeight = Math.min(this.swapchainHeight, textureView.getHeight(0))
            val srcOffsets = VkOffset3D.calloc(2, stack)
            srcOffsets.x(0).y(0).z(0)
            srcOffsets.position(1)
            srcOffsets.x(copyWidth).y(copyHeight).z(1)
            srcOffsets.position(0)
            val stretch = (copyWidth < this.swapchainWidth || copyHeight < this.swapchainHeight) && SodiumExtraMac.enabled()
            val dstWidth = if (stretch) this.swapchainWidth else copyWidth
            val dstHeight = if (stretch) this.swapchainHeight else copyHeight
            val dstOffsets = VkOffset3D.calloc(2, stack)
            dstOffsets.x(0).y(dstHeight).z(0)
            dstOffsets.position(1)
            dstOffsets.x(dstWidth).y(0).z(1)
            dstOffsets.position(0)
            val blitRegion = VkImageBlit.calloc(1, stack)
            setColorLayers(blitRegion.srcSubresource(), textureView.baseMipLevel())
            blitRegion.srcOffsets(srcOffsets)
            setColorLayers(blitRegion.dstSubresource(), 0)
            blitRegion.dstOffsets(dstOffsets)
            VK12.vkCmdBlitImage(commandBuffer, textureView.texture().uncheckedCast<VulkanGpuTexture>().vkImage(), 1, swapchainImage, 7, blitRegion, 0)
        } finally {
            stack.close()
        }
    }

    override fun present() {
        val presenter = this.directPresenter
        if (presenter != null) {
            val presentStart = if (GpuProfileFlag.ENABLED) GpuProfiler.presentStart() else 0L
            presenter.present()
            if (GpuProfileFlag.ENABLED)
                GpuProfiler.presentWait(presentStart, true)
            this.currentImageIndex = -1
            return
        }

        if (this.swapchainOutOfDate) {
            error("Attempt to use out of date swapchain")
        } else {
            val stack = MemoryStack.stackPush()

            try {
                val presentInfo = VkPresentInfoKHR.calloc(stack).`sType$Default`()
                presentInfo.pWaitSemaphores(stack.longs(this.presentSemaphores[this.currentImageIndex]))
                presentInfo.swapchainCount(1)
                presentInfo.pSwapchains(stack.longs(this.swapchain))
                presentInfo.pImageIndices(stack.ints(this.currentImageIndex))
                this.currentImageIndex = -1
                VulkanHooks.beforePresent(this.presentQueue, presentInfo, stack)
                val presentStart = if (GpuProfileFlag.ENABLED) GpuProfiler.presentStart() else 0L
                val result = KHRSwapchain.vkQueuePresentKHR(this.presentQueue, presentInfo)
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.presentWait(presentStart, true)
                VulkanHooks.afterPresent(this.presentQueue, presentInfo, result, stack)
                if (result == -1000001004) {
                    this.swapchainSuboptimal = true
                    this.swapchainOutOfDate = true
                    this.eatenException = SurfaceException("Failed to present image, swapchain out of date")
                } else if (result == 1000001003) {
                    this.swapchainSuboptimal = true
                } else {
                    VulkanUtils.crashIfFailure(this.device, result, "Failed to present image")
                }
            } finally {
                stack.close()
            }
        }
    }

    private fun recordAcquireBarrier(commandBuffer: VkCommandBuffer, swapchainImage: Long) {
        val stack = MemoryStack.stackPush()
        try {
            val imageBarrier = VkImageMemoryBarrier2.calloc(1, stack).`sType$Default`()
            imageBarrier.srcStageMask(0L)
            imageBarrier.srcAccessMask(0L)
            imageBarrier.dstStageMask(4096L)
            imageBarrier.dstAccessMask(4096L)
            imageBarrier.oldLayout(0)
            imageBarrier.newLayout(7)
            imageBarrier.srcQueueFamilyIndex(-1)
            imageBarrier.dstQueueFamilyIndex(-1)
            imageBarrier.image(swapchainImage)
            setColorRange(imageBarrier.subresourceRange())
            val depinfo = VkDependencyInfo.calloc(stack).`sType$Default`()
            depinfo.pImageMemoryBarriers(imageBarrier)
            VulkanSync.pipelineBarrier(commandBuffer, depinfo)
        } finally {
            stack.close()
        }
    }

    private fun recordPresentBarrier(commandBuffer: VkCommandBuffer, swapchainImage: Long, direct: Boolean) {
        val stack = MemoryStack.stackPush()
        try {
            val imageBarrier = VkImageMemoryBarrier2.calloc(1, stack).`sType$Default`()
            imageBarrier.srcStageMask(4096L)
            imageBarrier.srcAccessMask(4096L)
            imageBarrier.dstStageMask(65536L)
            imageBarrier.dstAccessMask(0L)
            imageBarrier.oldLayout(7)
            // IOSurfaces are read by Core Animation, not vkQueuePresentKHR, so they stay in GENERAL
            imageBarrier.newLayout(if (direct) 1 else 1000001002)
            imageBarrier.srcQueueFamilyIndex(-1)
            imageBarrier.dstQueueFamilyIndex(-1)
            imageBarrier.image(swapchainImage)
            setColorRange(imageBarrier.subresourceRange())
            val memoryBarrier = VkMemoryBarrier2.calloc(1, stack).`sType$Default`()
            memoryBarrier.srcStageMask(4096L)
            memoryBarrier.srcAccessMask(2048L)
            memoryBarrier.dstStageMask(65536L)
            memoryBarrier.dstAccessMask(98304L)
            val depinfo = VkDependencyInfo.calloc(stack).`sType$Default`()
            depinfo.pMemoryBarriers(memoryBarrier)
            depinfo.pImageMemoryBarriers(imageBarrier)
            VulkanSync.pipelineBarrier(commandBuffer, depinfo)
        } finally {
            stack.close()
        }
    }

    private fun setColorRange(range: VkImageSubresourceRange) {
        range.aspectMask(1)
        range.baseMipLevel(0)
        range.levelCount(1)
        range.baseArrayLayer(0)
        range.layerCount(1)
    }

    private fun setColorLayers(layers: VkImageSubresourceLayers, mipLevel: Int) {
        layers.aspectMask(1)
        layers.mipLevel(mipLevel)
        layers.baseArrayLayer(0)
        layers.layerCount(1)
    }

    private fun throwIfFailure(result: Int, message: String) {
        if (result == VK12.VK_ERROR_DEVICE_LOST) {
            VulkanUtils.crashIfFailure(this.device, result, message)
        }
        if (result < 0) {
            throw SurfaceException("${VulkanUtils.resultToString(result)}: $message")
        }
    }

    private companion object {
        private val LOGGER = LogUtils.getLogger()
    }
}
