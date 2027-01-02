package org.polyfrost.polydium.mixin.client.compat.streamproof;

//? if streamproof {
/*import java.util.function.Consumer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import win.transgirls.streamproof.Streamproof;

// Streamproof only hides the glyphs vanilla prepares. Mods like Tekst visit the text themselves and submit their own.
@Mixin(GuiRenderState.class)
public abstract class MixinStreamproofGlyphs {
    @Unique
    private boolean polydium$hideGlyphs;

    @ModifyVariable(method = "forEachText", at = @At("HEAD"), argsOnly = true)
    private Consumer<GuiTextRenderState> polydium$trackHiddenText(Consumer<GuiTextRenderState> consumer) {
        return text -> {
            polydium$hideGlyphs = Streamproof.renderStates.contains(text);
            consumer.accept(text);
            polydium$hideGlyphs = false;
        };
    }

    @Inject(method = "addGlyphToCurrentLayer", at = @At("HEAD"))
    private void polydium$hideGlyph(GuiElementRenderState glyph, CallbackInfo ci) {
        if (polydium$hideGlyphs) Streamproof.renderStates.add(glyph);
    }
}
*///?}
