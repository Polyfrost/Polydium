package org.polyfrost.polydium.vulkan.compat

//? if >= 26.1
import com.mojang.blaze3d.systems.CommandEncoderBackend
import com.mojang.renderpearl.api.textures.GpuTextureView
import java.util.Optional

// open so that mixins can cast to the interfaces they add
open class GpuSurface(private val backend: GpuSurfaceBackend) : AutoCloseable {
    private var hasImageAcquired = false
    private var hasBlittedTexture = false
    private var currentConfiguration = Optional.empty<GpuSurface.Configuration>()

    override fun close() {
        if (this.hasImageAcquired) {
            error("Cannot close a surface while it is acquired")
        } else {
            this.backend.close()
        }
    }

    fun closeAfterDeviceLoss() {
        this.hasImageAcquired = false
        this.backend.close()
    }

    @Throws(SurfaceException::class)
    fun configure(config: Configuration) {
        if (this.hasImageAcquired) {
            error("Cannot configure a surface while it is acquired")
        } else if (!this.supportedPresentModes().contains(config.presentMode)) {
            throw SurfaceException("Surface does not support present mode ${config.presentMode} (supported: ${this.supportedPresentModes()})")
        } else {
            this.backend.configure(config)
            this.currentConfiguration = Optional.of(config)
        }
    }

    fun releaseSwapchain() {
        if (this.hasImageAcquired) {
            error("Cannot release a surface while it is acquired")
        } else {
            this.backend.releaseSwapchain()
        }
    }

    fun currentConfiguration(): Optional<Configuration> = this.currentConfiguration

    fun supportedPresentModes(): Collection<PresentMode> = this.backend.supportedPresentModes()

    fun isSuboptimal(): Boolean = this.backend.isSuboptimal()

    fun isAcquired(): Boolean = this.hasImageAcquired

    @Throws(SurfaceException::class)
    fun acquireNextTexture() {
        this.checkCanAcquire()
        this.backend.acquireNextTexture()
        this.hasImageAcquired = true
        this.hasBlittedTexture = false
    }

    @Throws(SurfaceException::class)
    fun tryAcquireNextTexture(): Boolean {
        this.checkCanAcquire()
        if (!this.backend.tryAcquireNextTexture()) {
            return false
        }
        this.hasImageAcquired = true
        this.hasBlittedTexture = false
        return true
    }

    private fun checkCanAcquire() {
        if (this.hasImageAcquired) {
            error("Cannot acquire a surface while it is already acquired")
        } else if (this.currentConfiguration.isEmpty) {
            error("Cannot acquire an unconfigured surface")
        }
    }

    @Suppress("ThrowsCount") // each misuse gets its own message
    fun blitFromTexture(commandEncoder: CommandEncoderBackend, textureView: GpuTextureView) {
        if (commandEncoder.isInRenderPass()) {
            error("Close the existing render pass before presenting with a command encoder")
        } else if (!textureView.texture().format.hasColorAspect()) {
            error("Cannot present a non-color texture!")
        } else if ((textureView.texture().usage() and 2) == 0) {
            error("Color texture must have USAGE_COPY_SRC to presented to the screen")
        } else if (textureView.texture().depthOrLayers > 1) {
            throw UnsupportedOperationException("Textures with multiple depths or layers are not yet supported for presentation")
        } else if (!this.hasImageAcquired) {
            error("Cannot present to an unacquired surface")
        } else if (this.hasBlittedTexture) {
            error("Already blitted to this frame!")
        } else {
            this.backend.blitFromTexture(commandEncoder, textureView)
            this.hasBlittedTexture = true
        }
    }

    fun present() {
        if (!this.hasImageAcquired) {
            error("Cannot present to a surface if it isn't acquired")
        } else if (!this.hasBlittedTexture) {
            error("Must blit to surface before presenting!")
        } else {
            this.backend.present()
            this.hasImageAcquired = false
        }
    }

    @JvmRecord data class Configuration(val width: Int, val height: Int, val presentMode: PresentMode)

    enum class PresentMode {
        IMMEDIATE,
        MAILBOX,
        FIFO,
        FIFO_RELAXED;

        companion object {
            private val PRESENT_MODES_VSYNC = arrayOf(FIFO_RELAXED, FIFO)
            private val PRESENT_MODES_NO_VSYNC = arrayOf(IMMEDIATE, MAILBOX, FIFO)

            @JvmStatic fun getSupportedVsyncMode(supportedModes: Collection<PresentMode>, vsync: Boolean): PresentMode {
                val preferred = if (vsync) PRESENT_MODES_VSYNC else PRESENT_MODES_NO_VSYNC

                for (mode in preferred) {
                    if (supportedModes.contains(mode)) {
                        return mode
                    }
                }

                error("No supported presentation mode was found")
            }
        }
    }
}
