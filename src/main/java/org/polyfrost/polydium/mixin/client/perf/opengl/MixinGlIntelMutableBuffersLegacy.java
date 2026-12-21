package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.lwjgl.opengl.GL11;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Locale;

// Intel Gen8-12 iGPU drivers on Windows corrupt persistent-mapped staging uploads (missing or garbled
// glyphs, MC-308719). Reporting no ARB_buffer_storage makes BufferStorage pick mutable buffers there.
// Mesa and Arc handle persistent mapping fine and keep it.
@Mixin(targets = "com.mojang.blaze3d.opengl.BufferStorage")
public abstract class MixinGlIntelMutableBuffersLegacy {
    @ModifyExpressionValue(method = "create", at = @At(value = "FIELD", target = "Lorg/lwjgl/opengl/GLCapabilities;GL_ARB_buffer_storage:Z"), require = 0)
    private static boolean polydium$mutableBuffersOnIntel(boolean supported) {
        if (!supported) return false;
        String vendor = String.valueOf(GL11.glGetString(7936)).toLowerCase(Locale.ROOT);
        String renderer = String.valueOf(GL11.glGetString(7937)).toLowerCase(Locale.ROOT);
        String version = String.valueOf(GL11.glGetString(7938)).toLowerCase(Locale.ROOT);
        if (!vendor.contains("intel") || renderer.contains("arc") || version.contains("mesa")) return true;
        LoggerFactory.getLogger("polydium/perf").warn("Intel iGPU on OpenGL: using mutable buffers instead of persistent mapping");
        return false;
    }
}
*///?}
