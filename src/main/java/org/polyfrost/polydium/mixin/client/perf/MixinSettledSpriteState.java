package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.polyfrost.polydium.client.perf.SettledSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sodium Extra freezes a sprite by not ticking it, but only a tick clears vanilla's dirty flag, so a frozen sprite would be
 * redrawn with the same pixels on every atlas upload. Every tick moves the frame or sub frame, so an unchanged position means
 * the atlas already holds the result.
 */
@Mixin(SpriteContents.AnimationState.class)
public abstract class MixinSettledSpriteState implements SettledSprite {
    @Shadow
    private int frame;

    @Shadow
    private int subFrame;

    @Unique
    private int polydium$drawnFrame = -1;

    @Unique
    private int polydium$drawnSubFrame = -1;

    @Shadow
    public abstract boolean needsToDraw();

    @ModifyReturnValue(method = "needsToDraw", at = @At("RETURN"))
    private boolean polydium$skipSettled(boolean needsToDraw) {
        return needsToDraw && (this.frame != this.polydium$drawnFrame || this.subFrame != this.polydium$drawnSubFrame);
    }

    @Override
    public void polydium$settle() {
        if (this.needsToDraw()) {
            this.polydium$drawnFrame = this.frame;
            this.polydium$drawnSubFrame = this.subFrame;
        }
    }
}
//?}
