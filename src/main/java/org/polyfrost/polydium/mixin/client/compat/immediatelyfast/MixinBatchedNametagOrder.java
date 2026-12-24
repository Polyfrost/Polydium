package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/^import net.minecraft.client.renderer.RenderType;
^///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.core.BatchableBufferSource", remap = false)
public abstract class MixinBatchedNametagOrder {
    @Unique
    private static final int POLYDIUM$SORTED_ON_UPLOAD = 100_000_000;
    @Unique
    private static final int POLYDIUM$MINECRAFT_FONT = 2;
    @Unique
    private static final int POLYDIUM$AFTER_ENTITY_TEXTURES = 4;

    // ImmediatelyFast draws text in custom fonts (1) before text in minecraft fonts (2). A nametag's background is
    // see-through minecraft font text, so it covers names in a custom font. Only nametags and see-through text displays
    // use see-through text: it goes below normal text, background first. Normal text keeps its own order.
    @ModifyReturnValue(method = {"getRenderTypeOrder", "getLayerOrder"}, at = @At("RETURN"), remap = false, require = 0)
    private int polydium$seeThroughTextFirst(int order, @Local(argsOnly = true) RenderType type) {
        int font = order % POLYDIUM$SORTED_ON_UPLOAD;
        if (font <= 0 || font > POLYDIUM$MINECRAFT_FONT) return order;
        String name = ((RenderTypeNameAccessor) type).polydium$name();
        if (!name.startsWith("text")) return order;
        int rank = name.endsWith("see_through") ? POLYDIUM$MINECRAFT_FONT + 1 - font : POLYDIUM$MINECRAFT_FONT + font;
        return order - font + POLYDIUM$AFTER_ENTITY_TEXTURES + rank;
    }
}
*///?}
