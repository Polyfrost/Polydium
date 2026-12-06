package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 1.21.5 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//?}
//? if >= 1.21.8 && < 26.3
/*import org.spongepowered.asm.mixin.Shadow;*/
//? if >= 1.21.8 {
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import net.irisshaders.iris.pipeline.programs.IrisProgram;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else if >= 1.21.5 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import net.irisshaders.iris.gl.program.ProgramSamplers;
import net.irisshaders.iris.gl.program.ProgramUniforms;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

//? if >= 26.3 {
@Mixin(GlRenderPipeline.class)
public abstract class MixinIrisForeignProgramBind {
    @Unique
    private static IrisProgram polydium$current;

    @Inject(method = "bind", at = @At("HEAD"))
    private void polydium$clearPreviousIrisProgram(CallbackInfo ci) {
        polydium$switchTo(((GlRenderPipeline) (Object) this).program());
    }

    @Unique
    private static void polydium$switchTo(Object program) {
        IrisProgram previous = polydium$current;
        if (previous != null && previous != program && previous.iris$isSetUp()) {
            previous.iris$clearState();
        }
        polydium$current = program instanceof IrisProgram iris ? iris : null;
    }
}
//?} else if >= 1.21.8 {
/*@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlRenderPass")
public abstract class MixinIrisForeignProgramBind {
    @Unique
    private static IrisProgram polydium$current;

    @Shadow
    protected GlRenderPipeline pipeline;

    @Inject(method = "setPipeline", at = @At("TAIL"))
    private void polydium$clearPreviousIrisProgram(CallbackInfo ci) {
        polydium$switchTo(pipeline.program());
    }

    @Unique
    private static void polydium$switchTo(Object program) {
        IrisProgram previous = polydium$current;
        if (previous != null && previous != program && previous.iris$isSetUp()) {
            previous.iris$clearState();
        }
        polydium$current = program instanceof IrisProgram iris ? iris : null;
    }
}
*///?} else if >= 1.21.5 {
/*@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinIrisForeignProgramBind {
    @Inject(method = "trySetup", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glUseProgram(I)V"))
    private void polydium$dropStaleIrisListeners(CallbackInfoReturnable<Boolean> cir, @Local GlProgram program) {
        if (!(program instanceof ExtendedShader)) {
            ProgramUniforms.clearActiveUniforms();
            ProgramSamplers.clearActiveSamplers();
        }
    }
}
*///?}
