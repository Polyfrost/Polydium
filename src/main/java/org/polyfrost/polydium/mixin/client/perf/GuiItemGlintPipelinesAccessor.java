package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 && < 26.4 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipelines.class)
public interface GuiItemGlintPipelinesAccessor {
    @Accessor("GUI_TEXTURED_SNIPPET")
    static RenderPipeline.Snippet polydium$guiTexturedSnippet() {
        throw new AssertionError();
    }
}
*///?}
