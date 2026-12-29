package org.polyfrost.polydium.mixin.client.perf.sodium;

import net.minecraft.client.renderer.texture.TextureAtlas;
import org.polyfrost.polydium.client.perf.SpriteMarks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class MixinAnimatedSpriteMarksAtlas {
    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"))
    private void polydium$applySpriteMarks(CallbackInfo ci) {
        SpriteMarks.beforeAtlasTick();
    }
}
