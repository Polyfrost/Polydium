package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.4 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.render.GuiRenderer;
import org.polyfrost.polydium.client.perf.NoDepthPasses;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

@Mixin(GuiRenderer.class)
public abstract class MixinNoDepthGui {
    @Shadow
    @Final
    private List<?> draws;

    @ModifyArg(method = "executeDrawRange", at = @At(value = "INVOKE", target = NoDepthPasses.CREATE_RENDER_PASS), index = 3)
    private GpuTextureView polydium$dropUnusedDepth(GpuTextureView depth, @Local(argsOnly = true, ordinal = 0) int startIndex, @Local(argsOnly = true, ordinal = 1) int endIndex) {
        if (depth == null || !NoDepthPasses.enabled()) {
            return depth;
        }
        for (int i = startIndex; i < endIndex; i++) {
            if (NoDepthPasses.usesDepth(((MixinNoDepthGuiDraw) this.draws.get(i)).polydium$pipeline())) {
                return depth;
            }
        }
        return null;
    }
}
//?}
