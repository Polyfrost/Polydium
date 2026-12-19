package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.2 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gpu.device.context.VKIndirectContext", remap = false)
public abstract class MixinIndirectRingRotate {
    @Shadow
    private int currentOffset;

    // flawless frames (e.g. Flashback exports) rotate once per chunk update pass within a single submit,
    // which wraps the ring onto a fence for that same submit and throws; an untouched buffer has nothing to protect
    @WrapMethod(method = "rotate")
    private void polydium$inline$skipUnusedRotate(Operation<Void> original) {
        if (this.currentOffset != 0) {
            original.call();
        }
    }
}
//?}
