package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.GlHeuristics;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 26.3 forces mutable GL buffers on NVIDIA. That also turns persistent mapping off, so transient uploads go through
 * GlTransientMemory$Fallback instead of a write into an already mapped buffer: glBufferSubData up to 16 KiB (the push
 * constants of each chunk draw among them, see MixinGlFallbackSubDataUpload), map/unmap above that. NVIDIA supports
 * ARB_buffer_storage, so keep it there as on other vendors; Intel Gen7 still gets mutable buffers. Read once, when
 * the device is created.
 * Off by default: vanilla forced mutable buffers on NVIDIA to fix lag spikes (MC-307596). On an RTX 2080 (Linux, 620.73)
 * it gave +26-29% average FPS with better 1% lows, but 0.1% lows on moving scenes dropped about 12%; not yet tested on Windows.
 */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class MixinGlNvidiaBufferStorage {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlHeuristics;isNvidia()Z"), require = 0)
    private boolean polydium$keepBufferStorageOnNvidia(GlHeuristics heuristics, Operation<Boolean> original) {
        return !PolydiumToggles.glNvidiaBufferStorage && original.call(heuristics);
    }
}
//?}
