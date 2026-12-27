package org.polyfrost.polydium.mixin.client.perf.punchy;

import net.fabricmc.loader.api.FabricLoader;
//? if >= 26.3 {
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
//?} else {
/*import net.minecraft.client.renderer.ItemInHandRenderer;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if >= 26.3 {
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 1100)
//?} else {
/*@Mixin(value = ItemInHandRenderer.class, priority = 1100)
*///?}
public class MixinPunchyIrisHandRendererCache {
    @Unique
    private static final boolean POLYDIUM$IRIS_LOADED = FabricLoader.getInstance().isModLoaded("iris");

    @Inject(method = "punchy$resolveIrisHandRendererReflection", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void polydium$skipWithoutIris(CallbackInfoReturnable<Boolean> cir) {
        if (!POLYDIUM$IRIS_LOADED)
            cir.setReturnValue(false);
    }
}
