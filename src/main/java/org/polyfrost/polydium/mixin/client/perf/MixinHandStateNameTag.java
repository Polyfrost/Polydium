package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?} else
//import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.entity.EntityRenderer;
//? if >= 26.4
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.perf.HandStateExtraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public abstract class MixinHandStateNameTag {
    //? if >= 26.4 {
    @WrapOperation(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;shouldShowName(Lnet/minecraft/world/entity/Entity;D)Z"))
    private boolean polydium$skipHandNameTag(EntityRenderer<?, ?> instance, Entity entity, double distanceToCameraSq, Operation<Boolean> original) {
        return !HandStateExtraction.active && original.call(instance, entity, distanceToCameraSq);
    }
    //?} else {
    /*// Both name distances fail, so neither text is built and distanceToCameraSq is still set for the shadow.
    @ModifyExpressionValue(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;square(D)D"))
    private double polydium$skipHandNameTag(double maxDistanceSq) {
        return HandStateExtraction.active ? Double.NEGATIVE_INFINITY : maxDistanceSq;
    }
    *///?}
}
//?}
