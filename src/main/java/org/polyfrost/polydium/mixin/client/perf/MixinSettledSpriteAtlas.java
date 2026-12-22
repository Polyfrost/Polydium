package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.polyfrost.polydium.client.perf.SettledSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TextureAtlas.class)
public abstract class MixinSettledSpriteAtlas {
    @Shadow
    private List<SpriteContents.AnimationState> animatedTexturesStates;

    // needsToDraw is asked once per mip level, so positions are only recorded after the last one
    @WrapMethod(method = "uploadAnimationFrames")
    private void polydium$settleDrawnSprites(Operation<Void> original) {
        original.call();

        for (SpriteContents.AnimationState state : this.animatedTexturesStates)
            ((SettledSprite) state).polydium$settle();
    }
}
//?}
