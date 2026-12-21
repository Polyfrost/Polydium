package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.GlHeuristics;
import org.lwjgl.opengl.GL11;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Locale;

// Vanilla only forces mutable buffers for Intel Gen7 and NVIDIA. Intel Gen8-12 iGPU drivers on Windows
// corrupt persistent-mapped staging uploads (missing or garbled glyphs, MC-308719), so treat them the same.
// Mesa and Arc handle persistent mapping fine and keep it.
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class MixinGlIntelMutableBuffers {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlHeuristics;couldBeIntelGen7()Z"), require = 0)
    private boolean polydium$mutableBuffersOnIntel(GlHeuristics heuristics, Operation<Boolean> original) {
        if (original.call(heuristics)) return true;
        String vendor = String.valueOf(GL11.glGetString(7936)).toLowerCase(Locale.ROOT);
        String renderer = String.valueOf(GL11.glGetString(7937)).toLowerCase(Locale.ROOT);
        String version = String.valueOf(GL11.glGetString(7938)).toLowerCase(Locale.ROOT);
        if (!vendor.contains("intel") || renderer.contains("arc") || version.contains("mesa")) return false;
        LoggerFactory.getLogger("polydium/perf").warn("Intel iGPU on OpenGL: using mutable buffers instead of persistent mapping");
        return true;
    }
}
//?}
