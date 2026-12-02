package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public class MixinGuiItemGlintFoil {
    //~ if < 1.21.10 '"submit"' -> '"render"'
    @ModifyExpressionValue(method = "submit", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;foilType:Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;"))
    private ItemStackRenderState.FoilType polydium$skipFoil(ItemStackRenderState.FoilType type) {
        return GuiItemGlint.withoutFoil ? ItemStackRenderState.FoilType.NONE : type;
    }
}
//?}
