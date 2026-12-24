package org.polyfrost.polydium.compat;

//? if < 26.2 {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/^import net.minecraft.client.renderer.RenderType;
^///?}

public final class NametagBuffers implements MultiBufferSource {
    private static final NametagBuffers INSTANCE = new NametagBuffers();

    private MultiBufferSource buffers;
    //? if >= 1.21.11
    private boolean backgroundNext;

    private NametagBuffers() {
    }

    public static MultiBufferSource wrap(MultiBufferSource buffers) {
        INSTANCE.buffers = buffers;
        //? if >= 1.21.11
        INSTANCE.backgroundNext = true;
        return INSTANCE;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        //? if >= 1.21.11 {
        if (backgroundNext) {
            backgroundNext = false;
            return getBackgroundBuffer(type);
        }
        return buffers.getBuffer(type);
        //?} else
        //return buffers.getBuffer(((NametagType) type).polydium$forLetters());
    }

    public VertexConsumer getBackgroundBuffer(RenderType type) {
        return buffers.getBuffer(((NametagType) type).polydium$forBackground());
    }
}
*///?}
