package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass.RenderArea;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.irisshaders.iris.backend.WorldPassCommands;
import net.irisshaders.iris.pipeline.IrisRenderPipeline;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.targets.ColorAttachmentPlan;
import net.irisshaders.iris.targets.WorldRenderTargets.Phase;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.IrisMixedSizes;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Objects;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.WorldRenderPass", remap = false)
public class MixinIrisMixedSizePass {
    @Shadow
    @Final
    private IrisRenderingPipeline iris;
    @Shadow
    @Final
    private WorldPassCommands commands;
    @Shadow
    @Final
    private Phase phase;
    @Shadow
    @Final
    private @Nullable GpuTextureView depth;
    @Shadow
    @Final
    private RenderArea area;
    @Shadow
    private ColorAttachmentPlan attachmentPlan;
    @Shadow
    private IrisRenderPipeline pipeline;

    @Unique
    private @Nullable RenderArea polydium$area;

    // Packs scale the geometry themselves when they draw into a smaller target, so the viewport always covers the screen
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void polydium$useScreenViewport(CallbackInfo ci) {
        this.polydium$area = IrisMixedSizes.clip(this.area, this.iris.getWorldTargets().getFramebuffer(this.phase).getColorViews(), this.depth);

        if (this.phase != Phase.SHADOW) {
            RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            this.commands.setViewport(0, 0, main.width, main.height);
        }
    }

    // Iris skips its own switch, which rejects targets of another size, when the plan is already current
    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @ModifyExpressionValue(method = "setPipeline", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/targets/WorldRenderTargets;getAttachmentPlan(Lnet/irisshaders/iris/targets/WorldRenderTargets$Phase;Ljava/lang/String;)Lnet/irisshaders/iris/targets/ColorAttachmentPlan;"), require = 0)
    private ColorAttachmentPlan polydium$switchGroup(ColorAttachmentPlan next) {
        if (next == this.attachmentPlan) {
            return next;
        }

        List<GpuTextureView> colors = this.iris.getWorldTargets().getFramebuffer(this.phase, this.pipeline.shader().getName()).getColorViews();
        GpuTextureView any = this.depth != null || colors.isEmpty() ? this.depth : colors.getFirst();
        RenderArea current = Objects.requireNonNullElse(this.polydium$area, this.area);
        RenderArea shared = any == null ? current
                : IrisMixedSizes.clip(new RenderArea(0, 0, any.getWidth(0), any.getHeight(0)), colors, this.depth);

        this.commands.setAttachments(colors, this.depth, shared);
        this.attachmentPlan = next;

        if (!shared.equals(current)) {
            this.commands.enableScissor(shared.x(), shared.y(), shared.width(), shared.height());
            this.polydium$area = shared;
        }
        return next;
    }
}
//?}
