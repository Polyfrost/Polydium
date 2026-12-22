package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.TextureAtlas;
//? if >= 1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import org.polyfrost.polydium.client.perf.AnimationFilter;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TextureAtlas.class, priority = 1100)
public abstract class MixinSodiumExtraAnimationLookup {
    @Unique
    private @Nullable Map<Object, Supplier<Boolean>> polydium$animationFilter;

    @Unique
    private boolean polydium$animationFilterRead;

    @Dynamic("Added to TextureAtlas by Sodium Extra's MixinTextureAtlas (sodium_extra$shouldAnimate on 26.x, shouldAnimate before)")
    @AllowInjector.CancellableInject(reason = "Answers from a cached copy of the same filter; other mods' hooks at HEAD must still run")
    @Inject(method = {"sodium_extra$shouldAnimate", "shouldAnimate"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void polydium$lookUpAnimation(/*? if >= 1.21.11 {*/Identifier/*?} else {*//*ResourceLocation*//*?}*/ name, CallbackInfoReturnable<Boolean> cir) {
        if (name == null)
            return;

        if (!this.polydium$animationFilterRead) {
            this.polydium$animationFilterRead = true;
            try {
                Field lists = TextureAtlas.class.getDeclaredField("animatedSprites");
                lists.setAccessible(true);
                this.polydium$animationFilter = AnimationFilter.invert(lists.get(this));
            } catch (ReflectiveOperationException | RuntimeException e) {
                this.polydium$animationFilter = null;
            }
        }

        Map<Object, Supplier<Boolean>> filter = this.polydium$animationFilter;
        if (filter != null)
            cir.setReturnValue(AnimationFilter.shouldAnimate(filter, name));
    }
}
