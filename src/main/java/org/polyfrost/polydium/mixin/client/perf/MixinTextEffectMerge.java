package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 1.21.10 {
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
//?} else {
/*import net.minecraft.client.gui.font.glyphs.BakedGlyph;
*///?}
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.TextEffectRun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

//? if >= 1.21.8 {
@Mixin(targets = "net.minecraft.client.gui.Font$PreparedTextBuilder")
//?} else {
/*@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
*///?}
public abstract class MixinTextEffectMerge {
    //? if >= 1.21.10 {
    @Shadow
    private List<TextRenderable> effects;

    @Shadow
    protected abstract void markSize(float left, float top, float right, float bottom);

    @Unique
    private final TextEffectRun polydium$strikethrough = new TextEffectRun();
    @Unique
    private final TextEffectRun polydium$underline = new TextEffectRun();
    @Unique
    private @Nullable TextEffectRun polydium$pending;

    @WrapOperation(
            method = "accept(ILnet/minecraft/network/chat/Style;Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/glyphs/EffectGlyph;createEffect(FFFFFIIF)Lnet/minecraft/client/gui/font/TextRenderable;", ordinal = 0)
    )
    private TextRenderable polydium$extendStrikethrough(EffectGlyph glyph, float x0, float y0, float x1, float y1, float depth, int color, int shadowColor, float shadowOffset, Operation<TextRenderable> original) {
        return original.call(glyph, this.polydium$extend(this.polydium$strikethrough, x0, y0, x1, y1, depth, color, shadowColor, shadowOffset), y0, x1, y1, depth, color, shadowColor, shadowOffset);
    }

    @WrapOperation(
            method = "accept(ILnet/minecraft/network/chat/Style;Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/font/glyphs/EffectGlyph;createEffect(FFFFFIIF)Lnet/minecraft/client/gui/font/TextRenderable;", ordinal = 1)
    )
    private TextRenderable polydium$extendUnderline(EffectGlyph glyph, float x0, float y0, float x1, float y1, float depth, int color, int shadowColor, float shadowOffset, Operation<TextRenderable> original) {
        return original.call(glyph, this.polydium$extend(this.polydium$underline, x0, y0, x1, y1, depth, color, shadowColor, shadowOffset), y0, x1, y1, depth, color, shadowColor, shadowOffset);
    }

    @Unique
    private float polydium$extend(TextEffectRun run, float x0, float y0, float x1, float y1, float depth, int color, int shadowColor, float shadowOffset) {
        this.polydium$pending = run;
        if (PolydiumToggles.textEffectMerge && run.continues(x0, y0, y1, depth, color, shadowColor, shadowOffset)) {
            run.x1 = x1;
            run.extended = true;
            return run.x0;
        }
        run.start(x0, y0, x1, y1, depth, color, shadowColor, shadowOffset);
        return x0;
    }

    @Inject(method = "addEffect", at = @At("HEAD"), cancellable = true)
    private void polydium$replaceExtendedEffect(TextRenderable effect, CallbackInfo ci) {
        TextEffectRun run = this.polydium$pending;
        this.polydium$pending = null;
        if (run != null && run.extended) {
            this.effects.set(run.index, effect);
            this.markSize(effect.left(), effect.top(), effect.right(), effect.bottom());
            ci.cancel();
            return;
        }
        if (run != null) {
            run.index = this.effects == null ? 0 : this.effects.size();
        }
    }
    //?} else {
    /*@Shadow private List<BakedGlyph.Effect> effects;

    @Inject(method = "addEffect", at = @At("HEAD"), cancellable = true)
    private void polydium$extendPreviousEffect(BakedGlyph.Effect effect, CallbackInfo ci) {
        List<BakedGlyph.Effect> effects = this.effects;
        BakedGlyph.Effect next = effect;
        if (effects != null && PolydiumToggles.textEffectMerge && next.a == 1.0F) {
            int size = effects.size();
            for (int index = size - 1; index >= 0 && index >= size - 2; index--) {
                BakedGlyph.Effect previous = effects.get(index);
                if (previous.x1 - 1.0F == next.x0 && previous.y0 == next.y0 && previous.y1 == next.y1
                        && previous.depth == next.depth && previous.r == next.r && previous.g == next.g
                        && previous.b == next.b && previous.a == 1.0F) {
                    effects.set(index, new BakedGlyph.Effect(previous.x0, next.y0, next.x1, next.y1, next.depth,
                            next.r, next.g, next.b, 1.0F));
                    ci.cancel();
                    return;
                }
            }
        }
    }
    *///?}
}
