package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.11 {
//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?} else if >= 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
*///?} else {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.caffeinemc.mods.sodium.client.gl.shader.GlProgram;
import net.caffeinemc.mods.sodium.client.gl.shader.ShaderConstants;
*///?}
import net.minecraft.client.TextureFilteringMethod;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.TerrainSampling;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Sodium's program maps are not keyed on the filtering option, so they are emptied when it changes. The defines come from
 * the value seen by that check: if it is not applied, no define is added and Sodium's shader stays as it is.
 */
@Pseudo
//? if >= 26.4 {
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.shader.SodiumTerrainPipelines", remap = false)
//?} else {
/*@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer", remap = false)
*///?}
public abstract class MixinTerrainSampling {
    //? if >= 26.2 {
    @Shadow
    @Final
    private static Map<?, ?> programs;
    //? if >= 26.3 && < 26.4 {
    /*@Shadow
    @Final
    private static Map<?, ?> oitPrograms;
    *///?}
    @Unique
    private static TextureFilteringMethod polydium$filtering;
    //?} else {
    /*@Shadow
    @Final
    private Map<?, GlProgram<?>> programs;
    @Unique
    private TextureFilteringMethod polydium$programFiltering;
    @Unique
    private static TextureFilteringMethod polydium$filtering;
    *///?}

    //? if >= 26.4 {
    @Inject(method = "compileProgram", at = @At("HEAD"), require = 0, expect = 0)
    private static void polydium$dropStalePrograms(CallbackInfoReturnable<?> cir) {
    //?} else {
    /*@Inject(method = "compileProgram", at = @At("HEAD"), require = 0, expect = 0)
    private void polydium$dropStalePrograms(CallbackInfoReturnable<?> cir) {
    *///?}
        if (IrisShaders.packInUse()) {
            return;
        }
        TextureFilteringMethod filtering = TerrainSampling.method();
        //? if >= 26.2 {
        if (filtering != polydium$filtering) {
            programs.clear();
            //? if >= 26.3 && < 26.4
            //oitPrograms.clear();
            polydium$filtering = filtering;
        }
        //?} else {
        /*if (filtering != this.polydium$programFiltering) {
            this.programs.values().forEach(GlProgram::delete);
            this.programs.clear();
            this.polydium$programFiltering = filtering;
        }
        polydium$filtering = filtering;
        *///?}
    }

    //? if >= 26.4 {
    @ModifyExpressionValue(method = "createShader", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline;builder([Lcom/mojang/blaze3d/pipeline/RenderPipeline$Snippet;)Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;"), require = 0, expect = 0)
    private static RenderPipeline.Builder polydium$samplingDefines(RenderPipeline.Builder builder) {
        TerrainSampling.addDefines(polydium$filtering, builder::withShaderDefine);
        return builder;
    }
    //?} else if >= 26.2 {
    /*@ModifyReturnValue(method = "createShaderConstants", at = @At("RETURN"), require = 0, expect = 0)
    private static List<String> polydium$samplingDefines(List<String> defines) {
        TerrainSampling.addDefines(polydium$filtering, defines::add);
        return defines;
    }
    *///?} else {
    /*@ModifyExpressionValue(method = "createShaderConstants", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gl/shader/ShaderConstants;builder()Lnet/caffeinemc/mods/sodium/client/gl/shader/ShaderConstants$Builder;"), require = 0, expect = 0)
    private static ShaderConstants.Builder polydium$samplingDefines(ShaderConstants.Builder builder) {
        TerrainSampling.addDefines(polydium$filtering, builder::add);
        return builder;
    }
    *///?}
}
//?}
