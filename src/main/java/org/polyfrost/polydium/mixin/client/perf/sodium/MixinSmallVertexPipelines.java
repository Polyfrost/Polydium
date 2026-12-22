package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.4
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
//? if >= 26.4 {
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderCompilationParameters;
//?} else {
/*import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
*///?}
import org.polyfrost.polydium.client.perf.SmallTerrainVertex;
import org.polyfrost.polydium.client.perf.SmallTerrainVertexType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Iris always binds Sodium's own format here, so the binding is replaced where it is used. The attribute names differ from
 * Sodium's: a pipeline that gets only the binding or only the define does not compile, instead of drawing broken terrain.
 */
@Pseudo
//? if >= 26.4 {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.shader.SodiumTerrainPipelines", remap = false)
//?} else {
/*@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer", remap = false)
*///?}
public abstract class MixinSmallVertexPipelines {
    //? if >= 26.4 {
    @WrapOperation(method = "createShader", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;withVertexBinding(ILcom/mojang/blaze3d/vertex/VertexFormat;)Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;"), require = 0, expect = 0)
    private static RenderPipeline.Builder polydium$smallVertex(RenderPipeline.Builder builder, int slot, VertexFormat format, Operation<RenderPipeline.Builder> original, @Local(argsOnly = true) ShaderCompilationParameters parameters) {
        SmallTerrainVertex.hooked(SmallTerrainVertex.HOOK_BINDING);
        if (parameters.vertexType() != SmallTerrainVertexType.INSTANCE)
            return original.call(builder, slot, format);
        return original.call(builder, slot, SmallTerrainVertexType.FORMAT).withShaderDefine(SmallTerrainVertex.DEFINE);
    }
    //?} else {
    /*@Shadow
    @Final
    private static Map<?, ?> programs;
    @Shadow
    @Final
    private static Map<?, ?> oitPrograms;
    @Shadow
    @Final
    protected ChunkVertexType vertexType;
    @Unique
    private static boolean polydium$smallPrograms;

    // Sodium's program maps are not keyed on the vertex type
    @Inject(method = "compileProgram", at = @At("HEAD"), require = 0, expect = 0)
    private void polydium$dropOtherFormat(CallbackInfoReturnable<?> cir) {
        boolean small = this.vertexType == SmallTerrainVertexType.INSTANCE;
        if (small != polydium$smallPrograms) {
            programs.clear();
            oitPrograms.clear();
            polydium$smallPrograms = small;
        }
        SmallTerrainVertex.hooked(SmallTerrainVertex.HOOK_PROGRAMS);
    }

    @WrapOperation(method = {"createShader", "createOITShader"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;withVertexBinding(ILcom/mojang/blaze3d/vertex/VertexFormat;)Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;"), require = 0, expect = 0)
    private RenderPipeline.Builder polydium$smallVertex(RenderPipeline.Builder builder, int slot, VertexFormat format, Operation<RenderPipeline.Builder> original) {
        SmallTerrainVertex.hooked(SmallTerrainVertex.HOOK_BINDING);
        if (this.vertexType != SmallTerrainVertexType.INSTANCE)
            return original.call(builder, slot, format);
        return original.call(builder, slot, SmallTerrainVertexType.FORMAT).withShaderDefine(SmallTerrainVertex.DEFINE);
    }
    *///?}
}
//?}
