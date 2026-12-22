package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.polyfrost.polydium.client.perf.ItemMeshes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Applied early, so whatever other mods wrap around the same call stays outside and still runs
@Mixin(value = ItemFeatureRenderer.class, priority = 500)
public abstract class MixinItemMeshesPrepare {
    @Inject(method = "buildGroup", at = @At("HEAD"))
    private void polydium$beginMeshGroup(CallbackInfo ci) {
        ((ItemMeshes.Renderer) this).polydium$itemFrame().beginGroup();
    }

    @WrapWithCondition(method = "prepareSubmit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer;prepareMainSubmit(Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit;)V"))
    private boolean polydium$writeItem(ItemFeatureRenderer renderer, ItemFeatureRenderer.Submit submit) {
        return !ItemMeshes.add(submit, (ItemMeshes.Renderer) this);
    }

    //? if < 26.3 {
    /*@WrapWithCondition(method = "prepareSubmit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer;prepareFoilSubmit(Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit;)V"))
    private boolean polydium$writeGlint(ItemFeatureRenderer renderer, ItemFeatureRenderer.Submit submit) {
        return !ItemMeshes.addGlint(submit, (ItemMeshes.Renderer) this);
    }
    *///?}
}
//?}
