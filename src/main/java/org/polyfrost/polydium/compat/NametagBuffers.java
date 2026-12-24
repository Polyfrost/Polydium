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
    private static final NametagBuffers SEE_THROUGH = new NametagBuffers(NametagType.SEE_THROUGH);
    private static final NametagBuffers SNEAKING = new NametagBuffers(NametagType.SNEAKING);

    private final int pass;
    private MultiBufferSource buffers;

    private NametagBuffers(int pass) {
        this.pass = pass;
    }

    public static MultiBufferSource wrap(MultiBufferSource buffers, boolean seeThrough) {
        NametagBuffers wrapper = seeThrough ? SEE_THROUGH : SNEAKING;
        wrapper.buffers = buffers;
        return wrapper;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return buffers.getBuffer(((NametagType) type).polydium$forNametag(pass));
    }
}
*///?}
