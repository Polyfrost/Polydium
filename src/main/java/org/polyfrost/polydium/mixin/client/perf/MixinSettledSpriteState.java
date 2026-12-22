package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.polyfrost.polydium.client.perf.SettledSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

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
