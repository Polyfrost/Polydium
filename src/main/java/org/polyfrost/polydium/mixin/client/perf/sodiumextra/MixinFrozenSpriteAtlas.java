package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.polyfrost.polydium.client.perf.FreezableSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TextureAtlas.class, priority = 1100)
public abstract class MixinFrozenSpriteAtlas {
    @WrapOperation(method = "cycleAnimationFrames", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/SpriteContents$AnimationState;tick()V"))
    private void polydium$freezeUnlessTicked(SpriteContents.AnimationState state, Operation<Void> original) {
        ((FreezableSprite) state).polydium$freeze();
        original.call(state);
    }
}
//?}
