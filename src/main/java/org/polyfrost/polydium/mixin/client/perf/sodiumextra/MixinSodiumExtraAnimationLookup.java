package org.polyfrost.polydium.mixin.client.perf.sodiumextra;

import org.jspecify.annotations.Nullable;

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
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(value = TextureAtlas.class, priority = 1100)
public abstract class MixinSodiumExtraAnimationLookup {
    @Unique
    private @Nullable Map<Object, Supplier<Boolean>> polydium$animationFilter;

    @Unique
    private boolean polydium$animationFilterRead;

    @Dynamic("Added to TextureAtlas by Sodium Extra's MixinTextureAtlas (sodium_extra$shouldAnimate on 26.x, shouldAnimate before)")
    @WrapMethod(method = {"sodium_extra$shouldAnimate", "shouldAnimate"}, remap = false, require = 0)
    private boolean polydium$lookUpAnimation(/*? if >= 1.21.11 {*/Identifier/*?} else {*//*ResourceLocation*//*?}*/ name, Operation<Boolean> original) {
        if (name == null)
            return original.call(name);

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
        return filter != null ? AnimationFilter.shouldAnimate(filter, name) : original.call(name);
    }
}
