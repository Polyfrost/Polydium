package org.polyfrost.polydium.vulkan.compat

import com.mojang.renderpearl.api.textures.GpuTextureView

@JvmRecord data class RenderArea(val x: Int, val y: Int, val width: Int, val height: Int) {
    fun fillsTexture(texture: GpuTextureView): Boolean = this.x == 0 && this.y == 0 && this.width == texture.getWidth(0) && this.height == texture.getHeight(0)
}
