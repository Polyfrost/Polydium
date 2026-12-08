package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 && < 26.4 {
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.RenderPipelines;
import org.polyfrost.polydium.client.perf.NoDepthPasses;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(RenderTarget.class)
public abstract class MixinNoDepthOutlineBlit {
    @ModifyArg(method = "blitAndBlendToTexture", at = @At(value = "INVOKE", target = NoDepthPasses.CREATE_RENDER_PASS), index = 3)
    private GpuTextureView polydium$dropUnusedDepth(GpuTextureView depth) {
        return NoDepthPasses.depth(depth, RenderPipelines.ENTITY_OUTLINE_BLIT);
    }
}
//?}
