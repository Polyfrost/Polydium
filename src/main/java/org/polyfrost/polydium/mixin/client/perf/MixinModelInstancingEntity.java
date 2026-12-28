package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else
/*import net.minecraft.client.renderer.state.CameraRenderState;*/
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Around the renderer's own submit, without changing it: the fire check is the first thing after that call
@Mixin(EntityRenderDispatcher.class)
public abstract class MixinModelInstancingEntity {
    @ModifyReceiver(
            method = "submit",
            //? if >= 26.1 {
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
            //?} else
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V")*/
    )
    private EntityRenderer<?, ?> polydium$beginMob(EntityRenderer<?, ?> renderer, EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        ModelInstancing.beginEntity(state);
        return renderer;
    }

    @ModifyExpressionValue(
            method = "submit",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;displayFireAnimation:Z", opcode = Opcodes.GETFIELD)
    )
    private boolean polydium$endMob(boolean onFire, @Local(argsOnly = true) EntityRenderState state) {
        ModelInstancing.endEntity(state);
        return onFire;
    }

    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void polydium$dropInstancedMeshes(CallbackInfo ci) {
        ModelInstancing.resourcesReloaded();
    }
}
//?}
