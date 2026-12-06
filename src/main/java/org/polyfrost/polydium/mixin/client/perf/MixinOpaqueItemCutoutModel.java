package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.5 {
/*import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.SpriteTransparency;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;

@Mixin(ItemRenderer.class)
public abstract class MixinOpaqueItemCutoutModel {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemBlockRenderTypes;getRenderType(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType polydium$cutoutOpaqueItem(ItemStack stack, boolean fabulous, Operation<RenderType> original, @Local(argsOnly = true) BakedModel model) {
        RenderType type = original.call(stack, fabulous);
        if (PolydiumToggles.opaqueItemCutout && (type == Sheets.translucentItemSheet() || type == Sheets.translucentCullBlockSheet()) && !SpriteTransparency.modelHasTranslucent(model)) {
            return Sheets.cutoutBlockSheet();
        }
        return type;
    }
}
*///?}
