package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.vertex.VertexFormatElement

interface BufferBuilderElements {
    fun `polydium$getBufferElements`(): Array<VertexFormatElement>? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setBufferElements`(elements: Array<VertexFormatElement>) {
        throw UnsupportedOperationException()
    }
}
//?}
