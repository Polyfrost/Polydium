package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.4 {
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.render.GuiRenderer$Draw")
public interface MixinNoDepthGuiDraw {
    @Accessor("pipeline")
    RenderPipeline polydium$pipeline();
}
//?}
