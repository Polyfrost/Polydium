package org.polyfrost.polydium.compat

//? if < 26.2 {
/*import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.MultiBufferSource
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
//?} else {
/^import net.minecraft.client.renderer.RenderType
^///?}

object NametagBuffers : MultiBufferSource {
    private var buffers: MultiBufferSource? = null
    //? if >= 1.21.11
    private var backgroundNext = false

    @JvmStatic fun wrap(buffers: MultiBufferSource): MultiBufferSource {
        this.buffers = buffers
        //? if >= 1.21.11
        backgroundNext = true
        return this
    }

    override fun getBuffer(type: RenderType): VertexConsumer {
        //? if >= 1.21.11 {
        if (backgroundNext) {
            backgroundNext = false
            return getBackgroundBuffer(type)
        }
        return checkNotNull(buffers).getBuffer(type)
        //?} else
        //return checkNotNull(buffers).getBuffer(type.`polydium$forLetters`())
    }

    fun getBackgroundBuffer(type: RenderType): VertexConsumer = checkNotNull(buffers).getBuffer(type.`polydium$forBackground`())
}
*///?}
