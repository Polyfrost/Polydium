package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.2 {
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.perf.TransitionRefShare;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(Entity.class)
public class MixinTransitionRefHolder implements TransitionRefShare.Holder {
    @Unique
    private @Nullable WeakReference<Object> polydium$transitionRef;

    @Override
    public @Nullable WeakReference<Object> polydium$transitionRef() {
        return this.polydium$transitionRef;
    }

    @Override
    public void polydium$setTransitionRef(WeakReference<Object> ref) {
        this.polydium$transitionRef = ref;
    }
}
//?}
