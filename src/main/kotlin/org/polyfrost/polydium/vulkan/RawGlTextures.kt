package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import org.polyfrost.polydium.gl.GlInterop

/**
 * Textures that mods made with raw OpenGL and wrapped in a GlTexture of their own, as the Vulkan backend needs them.
 */
object RawGlTextures {
    private class Entry(val texture: VulkanGpuTexture) {
        val views = HashMap<Int, VulkanGpuTextureView>()
    }

    private val ENTRIES = HashMap<Int, Entry>()

    private fun entry(texture: GlTexture): Entry {
        val name = texture.glId()
        val known = ENTRIES[name]
        if (known != null && GlInterop.isCurrent(name, known.texture.vkImage())) return known
        forget(name)
        val image = GlInterop.share(name)
        val entry = Entry(VulkanGpuTexture(VulkanDevice.current(), texture, image.image(), image.format()))
        ENTRIES[name] = entry
        return entry
    }

    @JvmStatic fun texture(texture: GpuTexture): VulkanGpuTexture = entry(texture as GlTexture).texture

    @JvmStatic fun view(view: GpuTextureView): VulkanGpuTextureView {
        val entry = entry(view.texture() as GlTexture)
        return entry.views.getOrPut(view.baseMipLevel() shl 8 or view.mipLevels()) { VulkanGpuTextureView(VulkanDevice.current(), entry.texture, view.baseMipLevel(), view.mipLevels()) }
    }

    @JvmStatic fun renderTarget(view: GpuTextureView): VulkanGpuTextureView {
        GlInterop.renderTarget((view.texture() as GlTexture).glId())
        return view(view)
    }

    /**
     * Drops what was made for a texture whose image goes away.
     */
    @JvmStatic fun forget(name: Int) {
        val entry = ENTRIES.remove(name) ?: return
        entry.views.values.forEach(VulkanGpuTextureView::close)
        entry.texture.close()
    }
}

internal fun GpuTexture.vulkan(): VulkanGpuTexture = this as? VulkanGpuTexture ?: RawGlTextures.texture(this)

internal fun GpuTextureView.vulkan(): VulkanGpuTextureView = this as? VulkanGpuTextureView ?: RawGlTextures.view(this)

internal fun GpuTextureView.vulkanRenderTarget(): VulkanGpuTextureView = this as? VulkanGpuTextureView ?: RawGlTextures.renderTarget(this)
