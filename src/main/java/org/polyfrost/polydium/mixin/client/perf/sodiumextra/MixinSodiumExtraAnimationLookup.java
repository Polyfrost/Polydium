package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.TextureAtlas;
//? if >= 1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.AnimationFilter;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Sodium Extra asks shouldAnimate for every animated sprite (each tick on 1.21.11+, at atlas upload before); it scans six lists of names each time.
@Mixin(value = TextureAtlas.class, priority = 1100)
public abstract class MixinSodiumExtraAnimationLookup {
    @Unique
    private Map<Object, Supplier<Boolean>> polydium$animationFilter;

    @Unique
    private boolean polydium$animationFilterRead;

    @Dynamic("Added to TextureAtlas by Sodium Extra's MixinTextureAtlas (sodium_extra$shouldAnimate on 26.x, shouldAnimate before)")
    @Inject(method = {"sodium_extra$shouldAnimate", "shouldAnimate"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void polydium$lookUpAnimation(/*? if >= 1.21.11 {*/Identifier/*?} else {*//*ResourceLocation*//*?}*/ name, CallbackInfoReturnable<Boolean> cir) {
        if (!PolydiumToggles.sodiumExtraAnimationLookup || name == null)
            return;

        if (!this.polydium$animationFilterRead) {
            this.polydium$animationFilterRead = true;
            try {
                Field lists = TextureAtlas.class.getDeclaredField("animatedSprites");
                lists.setAccessible(true);
                this.polydium$animationFilter = AnimationFilter.invert(lists.get(this));
            } catch (ReflectiveOperationException | RuntimeException e) {
                this.polydium$animationFilter = null; // keep Sodium Extra's own scan
            }
        }

        Map<Object, Supplier<Boolean>> filter = this.polydium$animationFilter;
        if (filter != null)
            cir.setReturnValue(AnimationFilter.shouldAnimate(filter, name));
    }
}
