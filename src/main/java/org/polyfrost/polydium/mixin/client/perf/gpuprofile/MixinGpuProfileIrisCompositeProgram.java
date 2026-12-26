package org.polyfrost.polydium.mixin.client.perf.gpuprofile;

import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.CompositeProgram", remap = false)
public abstract class MixinGpuProfileIrisCompositeProgram {
    @Shadow
    @Final
    private String name;

    @Unique
    private boolean polydium$profiling;

    @Unique
    private long polydium$labels;

    @Inject(method = "draw", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/backend/RenderBackend;createRenderPass(Ljava/lang/String;Lnet/irisshaders/iris/backend/FramebufferDescription;Ljava/util/List;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lorg/joml/Vector2i;)Lnet/irisshaders/iris/backend/IrisRenderPass;"), require = 0)
    private void polydium$profileDraw(CallbackInfo ci) {
        if (!GpuProfiler.recording)
            return;

        this.polydium$labels = GpuProfiler.labels();
        GpuProfiler.pass("Iris " + this.name);
        GpuProfiler.beginDraw(null, "iris:composite", 1);
        this.polydium$profiling = true;
    }

    @Inject(method = "draw", at = @At("RETURN"), require = 0)
    private void polydium$profileDrawEnd(CallbackInfo ci) {
        if (!this.polydium$profiling)
            return;

        this.polydium$profiling = false;
        GpuProfiler.end(null);
        GpuProfiler.restoreLabels(this.polydium$labels);
    }
}
