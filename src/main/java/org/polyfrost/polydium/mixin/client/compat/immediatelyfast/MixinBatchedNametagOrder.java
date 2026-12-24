package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/^import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.RenderType;
^///?}
import org.polyfrost.polydium.compat.NametagType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.core.BatchableBufferSource", remap = false)
public abstract class MixinBatchedNametagOrder {
    @Unique
    private static final int POLYDIUM$TEXT_SHIFT = 8;

    // ImmediatelyFast draws text in custom fonts (1) before text in minecraft fonts (2). A nametag's background is
    // minecraft font text, so it covers names in a custom font. The shift makes room to draw the backgrounds before
    // all other text and after mob layers (up to 4), and keeps ImmediatelyFast's order for everything else.
    @ModifyReturnValue(method = {"getRenderTypeOrder", "getLayerOrder"}, at = @At("RETURN"), remap = false, require = 0)
    private int polydium$nametagsFirst(int order, @Local(argsOnly = true) RenderType type) {
        if (order == Integer.MAX_VALUE) return order;
        int rank = ((NametagType) type).polydium$backgroundRank();
        if (rank != 0) return rank;
        //? if >= 1.21.11 {
        return order == 0 ? 0 : order + POLYDIUM$TEXT_SHIFT;
        //?} else
        //return order == 0 || type.format() != DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP ? order : order + POLYDIUM$TEXT_SHIFT;
    }
}
*///?}
