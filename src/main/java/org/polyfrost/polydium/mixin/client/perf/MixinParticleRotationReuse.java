package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.SingleQuadParticle;
import org.joml.Quaternionf;
//? if < 1.21.1
/*import org.joml.Quaternionfc;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SingleQuadParticle.class)
public class MixinParticleRotationReuse {
    @Unique
    private static final Quaternionf polydium$ROTATION = new Quaternionf();

    @WrapOperation(
            //? if >= 26.1 {
            method = "extract(Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;Lnet/minecraft/client/Camera;F)V",
            //?} else if >= 1.21.10 {
            /*method = "extract(Lnet/minecraft/client/renderer/state/QuadParticleRenderState;Lnet/minecraft/client/Camera;F)V",
            *///?} else {
            /*method = "render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V",
            *///?}
            //? if >= 1.21.1 {
            at = @At(value = "NEW", target = "()Lorg/joml/Quaternionf;")
            //?} else
            /*at = @At(value = "NEW", target = "(Lorg/joml/Quaternionfc;)Lorg/joml/Quaternionf;")*/
    )
    //? if >= 1.21.1 {
    private Quaternionf polydium$reuseRotation(Operation<Quaternionf> original) {
        return polydium$ROTATION.identity();
    }
    //?} else {
    /*private Quaternionf polydium$reuseRotation(Quaternionfc rotation, Operation<Quaternionf> original) {
        return polydium$ROTATION.set(rotation);
    }
    *///?}
}
