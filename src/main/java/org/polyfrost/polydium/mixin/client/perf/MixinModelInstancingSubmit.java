package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.polyfrost.polydium.client.perf.ModelInstancingLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.Submit.class)
public abstract class MixinModelInstancingSubmit implements ModelInstancingLayer {
    @Unique
    private ModelInstancing.@Nullable Mob polydium$mob;
    @Unique
    private int polydium$mobSerial;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$joinCurrentMob(CallbackInfo ci) {
        ModelInstancing.submitted((ModelFeatureRenderer.Submit<?>) (Object) this, this);
    }

    @Override
    public void polydium$joinMob(ModelInstancing.Mob mob, int serial) {
        this.polydium$mob = mob;
        this.polydium$mobSerial = serial;
    }

    @Override
    public boolean polydium$isInstanced() {
        return ModelInstancing.isInstanced(this.polydium$mob, this.polydium$mobSerial);
    }
}
//?}
