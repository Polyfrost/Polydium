package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.polyfrost.polydium.client.perf.ItemMeshes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.class)
public abstract class MixinItemMeshesStack {
    @Shadow
    private int activeLayerCount;

    @Inject(method = "submit", at = @At("HEAD"))
    private void polydium$beginMeshStack(CallbackInfo ci) {
        ItemMeshes.beginStack(this.activeLayerCount);
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void polydium$endMeshStack(CallbackInfo ci) {
        ItemMeshes.endStack();
    }
}
//?}
