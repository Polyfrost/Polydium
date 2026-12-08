package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
//? if >= 26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitStage;
import java.util.function.Function;
*///?} else {
import net.minecraft.client.renderer.oit.OitPipelineSet;
//?}
import net.minecraft.client.renderer.rendertype.RenderSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderSetup.class)
public interface RenderSetupOitAccessor {
    //? if >= 26.4 {
    /*@Accessor("pipelineProvider")
    Function<OitStage, RenderPipeline> polydium$pipelineProvider();
    *///?} else {
    @Accessor("oitPipelineSet")
    OitPipelineSet polydium$oitPipelineSet();
    //?}
}
//?}
