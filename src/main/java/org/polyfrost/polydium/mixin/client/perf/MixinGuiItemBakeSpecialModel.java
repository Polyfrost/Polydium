package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import org.polyfrost.polydium.client.perf.GuiItemBake;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpecialModelWrapper.class)
public class MixinGuiItemBakeSpecialModel {
    @WrapWithCondition(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;setAnimated()V"))
    private boolean polydium$foil(ItemStackRenderState output) {
        ((GuiItemBake.Access) output).polydium$bake(GuiItemBake.FOIL | GuiItemBake.SPRITE);
        return false;
    }
}
//?}
