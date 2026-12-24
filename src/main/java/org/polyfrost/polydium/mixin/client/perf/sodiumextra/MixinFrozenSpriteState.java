package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.polyfrost.polydium.client.perf.FreezableSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpriteContents.AnimationState.class)
public abstract class MixinFrozenSpriteState implements FreezableSprite {
    @Unique
    private boolean polydium$frozen;

    @Override
    public void polydium$freeze() {
        this.polydium$frozen = true;
    }

    @WrapMethod(method = "tick")
    private void polydium$unfreeze(Operation<Void> original) {
        this.polydium$frozen = false;
        original.call();
    }

    @ModifyReturnValue(method = "needsToDraw", at = @At("RETURN"))
    private boolean polydium$skipFrozen(boolean needsToDraw) {
        return needsToDraw && !this.polydium$frozen;
    }
}
//?}
