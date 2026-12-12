package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import com.mojang.blaze3d.vertex.VertexFormatElement;

public interface BufferBuilderElements {
    VertexFormatElement[] polydium$getBufferElements();

    void polydium$setBufferElements(VertexFormatElement[] elements);
}
//?}
