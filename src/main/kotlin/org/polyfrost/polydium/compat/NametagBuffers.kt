package org.polyfrost.polydium.compat

//? if < 26.2 {
/*import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.MultiBufferSource
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
//?} else {
/^import net.minecraft.client.renderer.RenderType
^///?}
import org.polyfrost.polydium.client.perf.uncheckedCast

object NametagBuffers : MultiBufferSource {
    private lateinit var buffers: MultiBufferSource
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
        return buffers.getBuffer(type)
        //?} else
        //return buffers.getBuffer(type.uncheckedCast<NametagType>().`polydium$forLetters`())
    }

    fun getBackgroundBuffer(type: RenderType): VertexConsumer = buffers.getBuffer(type.uncheckedCast<NametagType>().`polydium$forBackground`())
}
*///?}
