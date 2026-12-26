package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.lwjgl.system.MemoryStack;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.perf.RenderThreadStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = MemoryStack.class, remap = false)
public class MixinRenderThreadStack {
    @AllowInjector.OriginalCall(reason = "Runs on nearly every native call; no known mod hooks it")
    @WrapMethod(method = "stackGet")
    private static @Nullable MemoryStack polydium$inline$renderThreadStack(Operation<MemoryStack> original) {
        if (RenderThreadStack.isOwner()) {
            return RenderThreadStack.stack();
        }
        return original.call();
    }
}
//?}
