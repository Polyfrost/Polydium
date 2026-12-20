package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CapturedRenderingState", remap = false)
public class MixinIrisParticleIdPerThread {
    @WrapMethod(method = "getCurrentRenderedParticle", require = 0)
    private int polydium$inline$workerParticleId(Operation<Integer> original) {
        return Thread.currentThread() instanceof ParticleParallelExtract.Worker worker ? worker.irisParticleId : original.call();
    }

    @WrapMethod(method = "setCurrentRenderedParticle", require = 0)
    private void polydium$inline$setWorkerParticleId(int id, Operation<Void> original) {
        if (Thread.currentThread() instanceof ParticleParallelExtract.Worker worker) {
            worker.irisParticleId = id;
        } else {
            original.call(id);
        }
    }
}
//?}
