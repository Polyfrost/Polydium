package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Applied early, so whatever other mods wrap around the same call stays outside and still runs
@Mixin(value = ModelFeatureRenderer.class, priority = 500)
public abstract class MixinModelInstancingPrepare {
    @WrapWithCondition(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private boolean polydium$writeVertices(Model<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, @Local(argsOnly = true) ModelFeatureRenderer.Submit<?> submit) {
        if (!((ModelInstancing.Layer) (Object) submit).polydium$isInstanced()) {
            return true;
        }
        ModelInstancing.add(submit, (ModelInstancing.Renderer) this, poseStack, light, overlay, color);
        return false;
    }
}
//?}
