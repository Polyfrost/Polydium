package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import com.mojang.renderpearl.api.commands.RenderPass.RenderArea;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.polyfrost.polydium.client.perf.IrisMixedSizes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;
import java.util.Objects;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanRenderBackend", remap = false)
public class MixinIrisMixedSizeVulkanPass {
    // Iris takes the area from the first target only, and Vulkan needs it to fit every attachment
    @ModifyVariable(method = "createRenderPass(Lcom/mojang/renderpearl/api/commands/RenderPassDescriptor;)Lnet/irisshaders/iris/backend/WorldPassCommands;", at = @At("HEAD"), argsOnly = true, require = 0)
    private RenderPassDescriptor polydium$fitArea(RenderPassDescriptor descriptor) {
        List<GpuTextureView> colors = descriptor.colorAttachments().stream().filter(Objects::nonNull).map(RenderPassDescriptor.Attachment::textureView).toList();
        RenderArea area = IrisMixedSizes.clip(descriptor.renderArea(), colors,
            descriptor.depthAttachment() == null ? null : descriptor.depthAttachment().textureView());
        return area.equals(descriptor.renderArea()) ? descriptor
            : new RenderPassDescriptor(descriptor.label(), descriptor.colorAttachments(), descriptor.depthAttachment(), area);
    }
}
*///?}
