package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BufferBuilder.class)
public interface ParticleBufferBuilderAccessor {
    @Accessor("format")
    VertexFormat polydium$format();

    @Accessor("buffer")
    ByteBufferBuilder polydium$buffer();

    @Accessor("vertexSize")
    int polydium$vertexSize();

    @Accessor("vertices")
    int polydium$vertices();

    @Accessor("vertices")
    void polydium$setVertices(int vertices);

    @Accessor("vertexPointer")
    void polydium$setVertexPointer(long pointer);

    @Accessor("elementsToFill")
    void polydium$setElementsToFill(int elements);
}
//?} else {
/*import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.nio.ByteBuffer;

@Mixin(BufferBuilder.class)
public interface ParticleBufferBuilderAccessor {
    @Accessor("buffer")
    ByteBuffer polydium$buffer();

    @Accessor("nextElementByte")
    int polydium$nextElementByte();

    @Accessor("nextElementByte")
    void polydium$setNextElementByte(int nextElementByte);

    @Accessor("vertices")
    int polydium$vertices();

    @Accessor("vertices")
    void polydium$setVertices(int vertices);

    @Invoker("ensureCapacity")
    void polydium$ensureCapacity(int bytes);
}
*///?}
