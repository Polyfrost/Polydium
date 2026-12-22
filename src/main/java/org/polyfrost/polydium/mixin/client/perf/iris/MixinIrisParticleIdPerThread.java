package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 1.21.10 {
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CapturedRenderingState", remap = false)
public class MixinIrisParticleIdPerThread {
    @AllowInjector.CancellableInject(reason = "Answers from the worker's own copy; other mods' hooks at HEAD must still run")
    @Inject(method = "getCurrentRenderedParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$workerParticleId(CallbackInfoReturnable<Integer> cir) {
        if (Thread.currentThread() instanceof ParticleParallelExtract.Worker worker)
            cir.setReturnValue(worker.irisParticleId);
    }

    @AllowInjector.CancellableInject(reason = "Stores the ID in the worker's own copy; other mods' hooks at HEAD must still run")
    @Inject(method = "setCurrentRenderedParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$setWorkerParticleId(int id, CallbackInfo ci) {
        if (Thread.currentThread() instanceof ParticleParallelExtract.Worker worker) {
            worker.irisParticleId = id;
            ci.cancel();
        }
    }
}
//?}
