package org.polyfrost.polydium.vulkan.compat

//? if >= 26.1
import com.mojang.blaze3d.systems.CommandEncoderBackend
import com.mojang.renderpearl.api.textures.GpuTextureView

interface GpuSurfaceBackend : AutoCloseable {
    fun configure(config: GpuSurface.Configuration)

    fun isSuboptimal(): Boolean

    fun releaseSwapchain()

    fun acquireNextTexture()

    fun tryAcquireNextTexture(): Boolean

    fun blitFromTexture(commandEncoder: CommandEncoderBackend, textureView: GpuTextureView)

    fun present()

    override fun close()

    fun supportedPresentModes(): Collection<GpuSurface.PresentMode>
}
