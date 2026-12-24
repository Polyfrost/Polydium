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

    private NametagBuffers() {
    }

    public static MultiBufferSource wrap(MultiBufferSource buffers) {
        INSTANCE.buffers = buffers;
        return INSTANCE;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return buffers.getBuffer(((NametagType) type).polydium$forNametag());
    }
}
*///?}
