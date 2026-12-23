package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.polyfrost.polydium.client.perf.FreezableSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteContents.AnimationState.class)
public abstract class MixinFrozenSpriteState implements FreezableSprite {
    @Unique
    private boolean polydium$frozen;

    @Override
    public void polydium$freeze() {
        this.polydium$frozen = true;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void polydium$unfreeze(CallbackInfo ci) {
        this.polydium$frozen = false;
    }

    @ModifyReturnValue(method = "needsToDraw", at = @At("RETURN"))
    private boolean polydium$skipFrozen(boolean needsToDraw) {
        return needsToDraw && !this.polydium$frozen;
    }
}
//?}
