package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.render.GuiRenderer;
import org.polyfrost.polydium.vulkan.OwoVulkan;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(value = GuiRenderer.class, priority = 1500)
public class MixinVulkanOwoBlur {

    @Shadow
    @Final
    private List<?> draws;

    @AllowInjector.OriginalCall(reason = "Splits owo's draw range around blur draws, so each part is drawn by its own call")
    @WrapMethod(method = "executeDrawRange")
    private void polydium$splitAtBlur(
            Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice fogBuffer, GpuBufferSlice dynamicTransforms, GpuBuffer indexBuffer,
            VertexFormat.IndexType indexType, int startIndex, int endIndex, Operation<Void> original
    ) {
        if (!VulkanActive.active) {
            original.call(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, startIndex, endIndex);
            return;
        }

        int segStart = startIndex;
        for (int i = startIndex; i < endIndex; i++) {
            if (!OwoVulkan.isBlur(this.draws.get(i))) continue;

            if (i > segStart) {
                original.call(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, segStart, i);
            }

            GpuTexture color = mainRenderTarget.getColorTexture();
            GpuTexture blurred = OwoVulkan.blurInput().getColorTexture();
            if (color != null && blurred != null) {
                RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(color, blurred, 0, 0, 0, 0, 0, mainRenderTarget.width, mainRenderTarget.height);
            }
            original.call(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, i, i + 1);
            segStart = i + 1;
        }

        if (segStart < endIndex) {
            original.call(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, segStart, endIndex);
        }
    }
}
