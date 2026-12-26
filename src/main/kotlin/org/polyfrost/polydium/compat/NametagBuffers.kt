package org.polyfrost.polydium.compat

//? if < 1.21.11 {
/*import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType

object NametagBuffers : MultiBufferSource {
    private var buffers: MultiBufferSource? = null

    @JvmStatic fun wrap(buffers: MultiBufferSource): MultiBufferSource {
        this.buffers = buffers
        return this
    }

    override fun getBuffer(type: RenderType): VertexConsumer = checkNotNull(buffers).getBuffer(type.`polydium$forLetters`())

    fun getBackgroundBuffer(type: RenderType): VertexConsumer = checkNotNull(buffers).getBuffer(type.`polydium$forBackground`())
}
*///?}
