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
    private static final NametagBuffers SEE_THROUGH = new NametagBuffers(true);
    private static final NametagBuffers SNEAKING = new NametagBuffers(false);

    private final boolean seeThrough;
    private MultiBufferSource buffers;

    private NametagBuffers(boolean seeThrough) {
        this.seeThrough = seeThrough;
    }

    public static MultiBufferSource wrap(MultiBufferSource buffers, boolean seeThrough) {
        NametagBuffers wrapper = seeThrough ? SEE_THROUGH : SNEAKING;
        wrapper.buffers = buffers;
        return wrapper;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return buffers.getBuffer(((NametagType) type).polydium$forNametag(seeThrough));
    }
}
*///?}
