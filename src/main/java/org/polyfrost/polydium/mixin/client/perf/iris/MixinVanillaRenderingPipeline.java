package org.polyfrost.polydium.mixin.client.perf.iris;

//? if < 26.3 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.VanillaRenderingPipeline", remap = false)
public class MixinVanillaRenderingPipeline {
    @WrapWithCondition(method = "beginLevelRendering", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glUseProgram(I)V"), require = 0, expect = 0)
    private boolean polydium$skipUseProgram(int program) {
        return false;
    }
}
*///?}
