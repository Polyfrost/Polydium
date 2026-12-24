package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.renderer.culling.Frustum;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
//?} else
/*import net.minecraft.client.renderer.state.ParticleGroupRenderState;*/
import org.polyfrost.polydium.client.perf.ParticleExtractJoins;
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Joins a particle extraction left running before particles are ticked or the level changes under it, and before the
 * engine extracts a group from outside the game. Any of these may miss (another mod rewriting the method) without
 * stopping the game: each has its own injection, and overlap only starts once every one has been seen running.
 */
@Mixin(ParticleEngine.class)
public abstract class MixinParticleExtractJoinEngine {
    @Inject(method = "tick", at = @At("HEAD"), order = 800, require = 0)
    private void polydium$joinExtractBeforeTick(CallbackInfo ci) {
        ParticleParallelExtract.joining(ParticleExtractJoins.Join.TICK);
    }

    @Inject(method = "setLevel", at = @At("HEAD"), order = 800, require = 0)
    private void polydium$joinExtractBeforeSetLevel(CallbackInfo ci) {
        ParticleParallelExtract.joiningToDrop(ParticleExtractJoins.Join.SET_LEVEL);
    }

    @Inject(method = "clearParticles", at = @At("HEAD"), order = 800, require = 0)
    private void polydium$joinExtractBeforeClear(CallbackInfo ci) {
        ParticleParallelExtract.joining(ParticleExtractJoins.Join.CLEAR_PARTICLES);
    }

    //? if >= 26.1 {
    @WrapOperation(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleGroup;extractRenderState(Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/Camera;F)Lnet/minecraft/client/renderer/state/level/ParticleGroupRenderState;"), require = 0)
    //?} else
    /*@WrapOperation(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleGroup;extractRenderState(Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/Camera;F)Lnet/minecraft/client/renderer/state/ParticleGroupRenderState;"), require = 0)*/
    private ParticleGroupRenderState polydium$joinBeforeGroup(ParticleGroup<?> group, Frustum frustum, Camera camera, float partialTick, Operation<ParticleGroupRenderState> original) {
        ParticleParallelExtract.dispatching(group);
        return original.call(group, frustum, camera, partialTick);
    }
}
//?}
