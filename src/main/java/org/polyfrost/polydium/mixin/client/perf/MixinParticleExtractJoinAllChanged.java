package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.1 && < 26.2 {
/*import net.minecraft.client.renderer.LevelRenderer;
import org.polyfrost.polydium.client.perf.ParticleExtractJoins;
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^*
 * Joins a particle extraction left running before Sodium throws away the terrain the workers look up. Only on 26.1 can that
 * happen between extraction and submit: Iris sets up its pipeline there. It normally has one by then, but after a shader
 * reload that failed half way it has none. Entering a world runs this too, so overlap waits until it has been seen.
 * Listed in PolydiumMixinPlugin.getMixins, which keeps the other versions' mixin list as it was.
 ^/
@Mixin(LevelRenderer.class)
public abstract class MixinParticleExtractJoinAllChanged {
    @Inject(method = "allChanged", at = @At("HEAD"), order = 800, require = 0)
    private void polydium$joinExtractBeforeAllChanged(CallbackInfo ci) {
        ParticleParallelExtract.joining(ParticleExtractJoins.Join.ALL_CHANGED);
    }
}
*///?}
