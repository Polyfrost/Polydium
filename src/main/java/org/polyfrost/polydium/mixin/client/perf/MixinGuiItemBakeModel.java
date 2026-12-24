package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import org.polyfrost.polydium.client.perf.GuiItemBake;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//~ if < 26.1 'CuboidItemModelWrapper' -> 'BlockModelWrapper'
@Mixin(targets = "net.minecraft.client.renderer.item.CuboidItemModelWrapper")
public class MixinGuiItemBakeModel {
    @Shadow @Final private ModelRenderProperties properties;

    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setFoilType(Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"))
    private ItemStackRenderState.FoilType polydium$bakeFoil(ItemStackRenderState.FoilType type, @Local(argsOnly = true) ItemStackRenderState output) {
        GuiItemBake.Access access = (GuiItemBake.Access) output;
        boolean overlaid = (access.polydium$baked() & GuiItemBake.GLINT) != 0;
        // Block-lit models are 3D, so their foil comes from vanilla's glint draw instead of the flat overlay
        if (!GuiItemBake.glint(type) || this.properties.usesBlockLight()) {
            access.polydium$bake(GuiItemBake.FOIL);
            return type;
        }
        if (!overlaid) {
            //~ if < 26.1 'particleMaterial().sprite()' -> 'particleIcon()'
            access.polydium$setGlintSprite(this.properties.particleMaterial().sprite());
            access.polydium$bake(GuiItemBake.GLINT);
        }
        return type;
    }

    @WrapWithCondition(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;setAnimated()V", ordinal = 0))
    private boolean polydium$foil(ItemStackRenderState output) {
        return (((GuiItemBake.Access) output).polydium$baked() & (GuiItemBake.GLINT | GuiItemBake.FOIL)) == 0;
    }

    @WrapWithCondition(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;setAnimated()V", ordinal = 1))
    private boolean polydium$animatedSprite(ItemStackRenderState output) {
        ((GuiItemBake.Access) output).polydium$bake(GuiItemBake.SPRITE);
        return false;
    }
}
//?}
