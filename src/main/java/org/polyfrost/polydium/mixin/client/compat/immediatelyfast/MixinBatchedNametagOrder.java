package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/^import net.minecraft.client.renderer.RenderType;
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
    private static final int POLYDIUM$TEXT = 100_000_000;
    @Unique
    private static final int POLYDIUM$MINECRAFT_FONT = 2;
    @Unique
    private static final int POLYDIUM$SPACING = 8;

    // ImmediatelyFast draws text in custom fonts (1) before text in minecraft fonts (2). A nametag's background is
    // minecraft font text, so it covers names in a custom font. The spacing makes room to draw nametags before all
    // other text, background first, and keeps ImmediatelyFast's order for everything else.
    @ModifyReturnValue(method = {"getRenderTypeOrder", "getLayerOrder"}, at = @At("RETURN"), remap = false, require = 0)
    private int polydium$nametagsFirst(int order, @Local(argsOnly = true) RenderType type) {
        if (order == Integer.MAX_VALUE) return order;
        int font = order - POLYDIUM$TEXT;
        int pass = ((NametagType) type).polydium$pass();
        if (pass == NametagType.NONE || font <= 0) return order * POLYDIUM$SPACING;
        return POLYDIUM$TEXT * POLYDIUM$SPACING + pass + POLYDIUM$MINECRAFT_FONT - font;
    }
}
*///?}
