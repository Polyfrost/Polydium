package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.polyfrost.polydium.client.perf.ModelInstancing;
//? if >= 26.2 {
import org.polyfrost.polydium.client.perf.ModelInstancingRenderer;
//?} else {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if < 26.2 {
/*import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

// Applied early, so whatever other mods wrap around the same call stays outside and still runs
@Mixin(value = ModelFeatureRenderer.class, priority = 500)
public abstract class MixinModelInstancingPrepare {
    //? if >= 26.2 {
    @WrapWithCondition(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private boolean polydium$writeVertices(Model<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, @Local(argsOnly = true) ModelFeatureRenderer.Submit<?> submit) {
        return !submit.polydium$isInstanced()
                || !ModelInstancing.add(submit, (ModelInstancingRenderer) (Object) this, poseStack, light, overlay, color);
    }
    //?} else {
    /*// The first call draws the model, the ones after it its outline and the breaking overlay
    @WrapWithCondition(method = "renderModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", ordinal = 0))
    private boolean polydium$writeVertices(Model<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, @Local(argsOnly = true) SubmitNodeStorage.ModelSubmit<?> submit, @Local(argsOnly = true) RenderType renderType) {
        return !submit.polydium$isInstanced() || !ModelInstancing.add(submit, renderType, poseStack, light, overlay, color);
    }

    @Inject(method = "renderBatch", at = @At("RETURN"))
    private void polydium$drawInstanced(CallbackInfo ci) {
        ModelInstancing.drawGroup();
    }
    *///?}
}
//?}
