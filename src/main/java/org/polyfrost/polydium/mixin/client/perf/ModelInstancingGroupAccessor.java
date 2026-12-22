package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderTypeFeatureRenderer.Group.class)
public interface ModelInstancingGroupAccessor {
    @Accessor("lastDraw")
    StagedVertexBuffer.Draw polydium$lastDraw();
}
//?}
