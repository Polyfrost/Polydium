package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.1 {
import org.polyfrost.polydium.client.perf.RgssFarSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Sends the RgssFarSkip flag in Sodium 0.9's terrain uniforms, written once per frame for both backends. The record's
 * constructor differs between versions; the flag is its only int in all of them.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager", remap = false)
public abstract class MixinRgssFarSkipGlobals {
    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/UniformBufferManager$GlobalUniforms;<init>"), require = 0)
    private int polydium$rgssFarSkip(int useRgss) {
        //? if < 26.3 {
        /*if (!RgssFarSkip.blockUsable())
            return useRgss;
        *///?}
        return RgssFarSkip.flag(useRgss != 0);
    }
}
//?}
