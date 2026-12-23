package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

//? if >= 1.21.11 {
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.polyfrost.polydium.client.perf.FreezableSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class MixinFrozenSpriteAtlas {
    @Shadow
    private List<SpriteContents.AnimationState> animatedTexturesStates;

    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"))
    private void polydium$freezeUntilTicked(CallbackInfo ci) {
        for (SpriteContents.AnimationState state : this.animatedTexturesStates)
            ((FreezableSprite) state).polydium$freeze();
    }
}
//?}
