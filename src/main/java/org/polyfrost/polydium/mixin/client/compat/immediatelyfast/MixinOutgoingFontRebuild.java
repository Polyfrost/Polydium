package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Options;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ShaderManager.class, priority = 1500)
public abstract class MixinOutgoingFontRebuild {
    // Shaders reload before fonts, so this would rebuild every font of the old packs right before they are thrown away.
    // ImmediatelyFast's config can turn its mixin off, so the method may be missing
    @WrapWithCondition(method = "immediatelyFast$reloadFontStorages", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/FontManager;updateOptions(Lnet/minecraft/client/Options;)V"), require = 0, expect = 0)
    private boolean polydium$skipOutgoingFonts(FontManager fonts, Options options) {
        return false;
    }
}
*///?}
