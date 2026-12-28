package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.2 {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The submit does not know its render type here, and other mods change it before this
@Mixin(ModelFeatureRenderer.Storage.class)
public abstract class MixinModelInstancingStorage {
    @Inject(method = "add", at = @At("HEAD"))
    private void polydium$joinCurrentMob(RenderType renderType, SubmitNodeStorage.ModelSubmit<?> submit, CallbackInfo ci) {
        ModelInstancing.submitted(submit, renderType, submit);
    }
}
*///?}
