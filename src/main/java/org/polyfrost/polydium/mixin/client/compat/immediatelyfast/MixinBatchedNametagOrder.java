package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if >= 1.21.11 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.core.BatchableBufferSource", remap = false)
public abstract class MixinBatchedNametagOrder {
    @Unique
    private static final int POLYDIUM$MINECRAFT_FONT_ORDER = 2;

    @ModifyReturnValue(method = "getRenderTypeOrder", at = @At("RETURN"), remap = false, require = 0)
    private int polydium$seeThroughTextFirst(int order, @Local(argsOnly = true) RenderType type) {
        if (order <= 0 || order > POLYDIUM$MINECRAFT_FONT_ORDER) return order;
        return ((RenderTypeNameAccessor) type).polydium$name().endsWith("see_through") ? 0 : order;
    }
}
*///?}
