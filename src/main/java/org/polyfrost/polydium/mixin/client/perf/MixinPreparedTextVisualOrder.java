package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.polyfrost.polydium.client.perf.VisualOrderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(/*? if >= 26.1 {*/GuiGraphicsExtractor/*?} else {*//*GuiGraphics*//*?}*/.class)
public abstract class MixinPreparedTextVisualOrder {
    @WrapOperation(
            method = /*? if >= 26.1 {*/"text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"/*?} else {*//*"drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"*//*?}*/,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/locale/Language;getVisualOrder(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;")
    )
    private FormattedCharSequence polydium$cachedVisualOrder(Language language, FormattedText formatted, Operation<FormattedCharSequence> original, @Local(argsOnly = true) String text) {
        if (!RenderSystem.isOnRenderThread()) {
            return original.call(language, formatted);
        }
        FormattedCharSequence cached = VisualOrderCache.get(language, text);
        if (cached != null) {
            return cached;
        }
        return VisualOrderCache.put(text, original.call(language, formatted));
    }
}
//?}
