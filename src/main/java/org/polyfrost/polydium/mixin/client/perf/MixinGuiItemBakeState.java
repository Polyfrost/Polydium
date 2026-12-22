package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.polyfrost.polydium.client.perf.GuiItemBake;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(ItemStackRenderState.class)
public class MixinGuiItemBakeState implements GuiItemBake.Access {
    @Unique
    private int polydium$baked;
    @Unique
    private @Nullable TextureAtlasSprite polydium$glintSprite;

    @Override
    public void polydium$bake(int reason) {
        this.polydium$baked |= reason;
    }

    @Override
    public int polydium$baked() {
        return this.polydium$baked;
    }

    @Override
    public void polydium$setGlintSprite(TextureAtlasSprite sprite) {
        this.polydium$glintSprite = sprite;
    }

    @Override
    public @Nullable TextureAtlasSprite polydium$glintSprite() {
        return this.polydium$glintSprite;
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private void polydium$clearBaked(CallbackInfo ci) {
        this.polydium$baked = 0;
    }

    @ModifyReturnValue(method = "isAnimated", at = @At("RETURN"))
    private boolean polydium$bakedAnimated(boolean original) {
        return original || (this.polydium$baked != 0 && GuiItemBake.animated((ItemStackRenderState) (Object) this));
    }
}
//?}
