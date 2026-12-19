package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import com.mojang.blaze3d.vertex.VertexFormatElement;

public interface BufferBuilderElements {
    default VertexFormatElement[] polydium$getBufferElements() {
        throw new UnsupportedOperationException();
    }

    default void polydium$setBufferElements(VertexFormatElement[] elements) {
        throw new UnsupportedOperationException();
    }
}
//?}
