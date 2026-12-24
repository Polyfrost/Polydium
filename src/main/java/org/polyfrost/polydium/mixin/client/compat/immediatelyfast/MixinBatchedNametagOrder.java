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

    // ImmediatelyFast draws all custom font text before all minecraft font text. A nametag's background is
    // see-through minecraft font text, so it would cover the normal text of names in a custom font.
    @ModifyReturnValue(method = {"getRenderTypeOrder", "getLayerOrder"}, at = @At("RETURN"), remap = false, require = 0)
    private int polydium$normalTextAfterSeeThrough(int order, @Local(argsOnly = true) RenderType type) {
        int font = order % POLYDIUM$SORTED_ON_UPLOAD;
        if (font <= 0 || font > POLYDIUM$MINECRAFT_FONT) return order;
        String name = ((RenderTypeNameAccessor) type).polydium$name();
        return name.startsWith("text") && !name.endsWith("see_through") ? order + POLYDIUM$MINECRAFT_FONT : order;
    }
}
*///?}
