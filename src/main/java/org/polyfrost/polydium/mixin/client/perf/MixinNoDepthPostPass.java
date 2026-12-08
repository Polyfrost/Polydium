package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.4 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.PostPass;
import org.polyfrost.polydium.client.perf.NoDepthPasses;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PostPass.class)
public abstract class MixinNoDepthPostPass {
    @Shadow
    @Final
    private RenderPipeline pipeline;

    @ModifyArg(method = /*? if >= 26.1 {*/"lambda$addToFrame$1"/*?} else {*//*"method_67884"*//*?}*/, at = @At(value = "INVOKE", target = NoDepthPasses.CREATE_RENDER_PASS), index = 3)
    private GpuTextureView polydium$dropUnusedDepth(GpuTextureView depth) {
        return NoDepthPasses.depth(depth, this.pipeline);
    }
}
//?}
