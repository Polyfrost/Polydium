package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.10 {
/*import net.minecraft.ChatFormatting;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatFormatting.class)
public abstract class MixinPlainNameStrip {
    // the upside-down check strips the name of every player and named mob twice per frame, and most have no codes
    @Inject(method = "stripFormatting", at = @At("HEAD"), cancellable = true)
    private static void polydium$skipPlainText(@Nullable String text, CallbackInfoReturnable<String> cir) {
        if (text != null && text.indexOf('§') < 0) {
            cir.setReturnValue(text);
        }
    }
}
*///?}
