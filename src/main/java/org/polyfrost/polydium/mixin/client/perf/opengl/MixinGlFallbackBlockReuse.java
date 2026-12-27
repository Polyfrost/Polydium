package org.polyfrost.polydium.mixin.client.perf.opengl;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.3 {
import com.mojang.renderpearl.backend.util.TransientBlockAllocator;
//?} else {
/*import com.mojang.renderpearl.backend.util.TransientBlockAllocator;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = /*? if >= 26.3 {*/"com.mojang.renderpearl.backend.opengl.GlTransientMemory$Fallback"/*?} else {*//*"com.mojang.blaze3d.opengl.GlTransientMemory$Fallback"*//*?}*/)
public abstract class MixinGlFallbackBlockReuse {
    @Shadow
    @Final
    private TransientBlockAllocator<?> blockAllocator;

    @Unique
    private @Nullable Runnable polydium$pendingRelease;

    @WrapOperation(method = "rotate", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
    private void polydium$releaseAfterFence(Runnable release, Operation<Void> original) {
        Runnable due = polydium$pendingRelease;
        polydium$pendingRelease = release;
        if (due != null) {
            original.call(due);
        }
    }

    @WrapMethod(method = "close")
    private void polydium$freeAllBlocks(Operation<Void> original) {
        original.call();
        Runnable pending = polydium$pendingRelease;
        polydium$pendingRelease = null;
        if (pending != null) {
            pending.run();
        }
        blockAllocator.close();
    }
}
//?}
