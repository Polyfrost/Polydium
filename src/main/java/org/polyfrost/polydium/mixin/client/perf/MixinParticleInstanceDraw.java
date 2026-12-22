package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.StagedVertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StagedVertexBuffer.Draw.class)
public interface MixinParticleInstanceDraw {
    @Accessor("format")
    VertexFormat polydium$format();
}
//?}
