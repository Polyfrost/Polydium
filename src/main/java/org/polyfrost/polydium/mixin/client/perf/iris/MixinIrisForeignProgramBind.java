package org.polyfrost.polydium.mixin.client.perf.iris;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.8 && < 26.3 {
/*import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import net.irisshaders.iris.pipeline.programs.IrisProgram;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlRenderPass")
public abstract class MixinIrisForeignProgramBind {
    @Unique
    private static @Nullable IrisProgram polydium$current;

    @Shadow
    protected GlRenderPipeline pipeline;

    @Inject(method = "setPipeline", at = @At("TAIL"))
    private void polydium$clearPreviousIrisProgram(CallbackInfo ci) {
        polydium$switchTo(pipeline.program());
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Unique
    private static void polydium$switchTo(Object program) {
        IrisProgram previous = polydium$current;
        if (previous != null && previous != program && previous.iris$isSetUp()) {
            previous.iris$clearState();
        }
        polydium$current = program instanceof IrisProgram iris ? iris : null;
    }
}
*///?}
