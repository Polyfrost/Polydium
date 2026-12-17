package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.3 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
//? if >= 26.2 {
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
//?} else
//import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/^* Sends vanilla's foil draws into the atlas' glint UV texture while {@link GuiItemGlint#capture} is set. ^/
@Mixin(/^? if >= 26.2 {^/PreparedRenderType/^?} else {^//^RenderType^//^?}^/.class)
public abstract class MixinGuiItemGlintCapture {
    @Shadow
    public abstract RenderPipeline pipeline();

    //? if >= 26.2 {
    @ModifyArg(method = "drawFromBuffer(Lcom/mojang/renderpearl/api/buffers/GpuBuffer;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;Lcom/mojang/renderpearl/api/pipeline/IndexType;III)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/Optional;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;"), index = 1)
    //?} else
    //@ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;"), index = 1)
    private GpuTextureView polydium$captureTarget(GpuTextureView color) {
        return GuiItemGlint.capture != null && this.pipeline() == RenderPipelines.GLINT ? GuiItemGlint.capture : color;
    }

    //? if >= 26.2 {
    @ModifyArg(method = "drawFromBuffer(Lcom/mojang/renderpearl/api/buffers/GpuBuffer;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;Lcom/mojang/renderpearl/api/pipeline/IndexType;III)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    //?} else
    //@ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    private RenderPipeline polydium$capturePipeline(RenderPipeline pipeline) {
        return GuiItemGlint.capture != null && pipeline == RenderPipelines.GLINT ? GuiItemGlint.CAPTURE : pipeline;
    }
}
*///?}
