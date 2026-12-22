package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.polyfrost.polydium.client.perf.VulkanBlendColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.IntBuffer;

@Mixin(VulkanRenderPipeline.class)
public abstract class MixinVulkanBlendConstantsPipeline implements VulkanBlendColor.Pipeline {
    @Unique
    private boolean polydium$readsBlendConstants;

    @Override
    public boolean polydium$readsBlendConstants() {
        return this.polydium$readsBlendConstants;
    }

    @Override
    public void polydium$setReadsBlendConstants() {
        this.polydium$readsBlendConstants = true;
    }

    @WrapOperation(method = "compile", at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;ints(II)Ljava/nio/IntBuffer;"), require = 1, allow = 1)
    private static IntBuffer polydium$addBlendConstants(MemoryStack stack, int first, int second, Operation<IntBuffer> original,
                                                        @Local VkPipelineColorBlendAttachmentState.Buffer attachments, @Share("readsBlendConstants") LocalBooleanRef readsBlendConstants) {
        for (int index = 0; index < attachments.capacity(); index++) {
            VkPipelineColorBlendAttachmentState attachment = attachments.get(index);
            if (polydium$isConstant(attachment.srcColorBlendFactor()) || polydium$isConstant(attachment.dstColorBlendFactor())
                || polydium$isConstant(attachment.srcAlphaBlendFactor()) || polydium$isConstant(attachment.dstAlphaBlendFactor())) {
                readsBlendConstants.set(true);
                return stack.ints(first, second, VK10.VK_DYNAMIC_STATE_BLEND_CONSTANTS);
            }
        }
        return original.call(stack, first, second);
    }

    @ModifyReturnValue(method = "compile", at = @At("RETURN"))
    private static VulkanRenderPipeline polydium$markBlendConstants(VulkanRenderPipeline pipeline, @Share("readsBlendConstants") LocalBooleanRef readsBlendConstants) {
        if (readsBlendConstants.get()) {
            ((VulkanBlendColor.Pipeline) (Object) pipeline).polydium$setReadsBlendConstants();
        }
        return pipeline;
    }

    @Unique
    private static boolean polydium$isConstant(int factor) {
        return factor >= VK10.VK_BLEND_FACTOR_CONSTANT_COLOR && factor <= VK10.VK_BLEND_FACTOR_ONE_MINUS_CONSTANT_ALPHA;
    }
}
//?}
