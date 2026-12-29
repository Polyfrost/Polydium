package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
//? if >= 26.3 {
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
//?} else {
/*import com.mojang.blaze3d.vulkan.VulkanBindGroupLayout;
import com.mojang.blaze3d.vulkan.VulkanGpuSampler;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import org.polyfrost.polydium.client.perf.VulkanLayoutSlots;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.HashMap;
*///?}
import it.unimi.dsi.fastutil.objects.ReferenceList;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.polyfrost.polydium.client.perf.VulkanPassPool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@SuppressWarnings({"ReferenceEquality", "NonApiType"}) // identity comparison on purpose
@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(VulkanRenderPass.class)
public abstract class MixinVulkanDescriptorPushSkip implements VulkanPassPool.Releasable {
    @Shadow
    protected VulkanRenderPipeline pipeline;

    @Shadow
    private boolean anyDescriptorDirty;

    @Shadow
    @Final
    private VkCommandBuffer commandBuffer;

    @Unique
    private boolean polydium$released;

    //? if >= 26.3 {
    @Shadow
    @Final
    protected ReferenceList<Object> uniforms;

    @WrapOperation(method = "<init>", at = @At(value = "NEW", target = "()Lit/unimi/dsi/fastutil/objects/ReferenceArrayList;"))
    private ReferenceArrayList<Object> polydium$pooledUniforms(Operation<ReferenceArrayList<Object>> original) {
        ReferenceArrayList<Object> list = VulkanPassPool.pollList();
        return list != null ? list : original.call();
    }

    @Override
    public void polydium$release() {
        if (this.polydium$released || !RenderSystem.isOnRenderThread()) {
            return;
        }
        this.polydium$released = true;
        if (this.uniforms instanceof ReferenceArrayList<Object> list) {
            VulkanPassPool.offer(list);
        }
    }
    //?} else {
    /*@Shadow
    @Final
    protected HashMap<String, GpuBufferSlice> uniforms;

    @Shadow
    @Final
    protected HashMap<String, Object> textures;

    @SuppressWarnings("NullAway.Init") // polydium$pollSlots sets it when the pass is created
    @Unique
    private Object[] polydium$uniformSlots;

    @SuppressWarnings("NullAway.Init") // polydium$pollSlots sets it when the pass is created
    @Unique
    private Object[] polydium$textureSlots;

    // not field initialisers, which Mixin drops for this class (see MixinInitialiserTest)
    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$pollSlots(CallbackInfo ci) {
        this.polydium$uniformSlots = VulkanPassPool.pollSlots();
        this.polydium$textureSlots = VulkanPassPool.pollSlots();
    }

    @WrapOperation(method = "<init>", at = @At(value = "NEW", target = "()Ljava/util/HashMap;"))
    private HashMap<Object, Object> polydium$pooledMap(Operation<HashMap<Object, Object>> original) {
        HashMap<Object, Object> map = VulkanPassPool.pollMap();
        return map != null ? map : original.call();
    }

    @Override
    public void polydium$release() {
        if (this.polydium$released || !RenderSystem.isOnRenderThread()) {
            return;
        }
        this.polydium$released = true;
        VulkanPassPool.offer(this.uniforms);
        VulkanPassPool.offer(this.textures);
        VulkanPassPool.offer(this.polydium$uniformSlots);
        VulkanPassPool.offer(this.polydium$textureSlots);
        this.polydium$uniformSlots = VulkanDynamicState.NO_SLOTS;
        this.polydium$textureSlots = VulkanDynamicState.NO_SLOTS;
    }

    @Coerce
    @WrapOperation(
        method = "bindTexture",
        at = @At(value = "NEW", target = "(Lcom/mojang/renderpearl/backend/vulkan/VulkanGpuTextureView;Lcom/mojang/blaze3d/vulkan/VulkanGpuSampler;)Lcom/mojang/renderpearl/backend/vulkan/VulkanRenderPass$TextureViewAndSampler;")
    )
    private Object polydium$sharedBinding(VulkanGpuTextureView view, VulkanGpuSampler sampler, Operation<Object> original) {
        Object binding = VulkanPassPool.binding(view, sampler);
        if (binding == null) {
            binding = original.call(view, sampler);
            VulkanPassPool.remember(binding);
        }
        return binding;
    }

    @WrapOperation(
        method = {
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
            "bindTexture"
        },
        at = @At(value = "INVOKE", target = "Ljava/util/HashMap;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
    )
    private Object polydium$mirrorSlot(HashMap<Object, Object> map, Object name, Object value, Operation<Object> original) {
        Object previous = original.call(map, name, value);
        if (!value.equals(previous)) {
            if (map == (Object) this.textures) {
                this.polydium$textureSlots = VulkanDynamicState.setSlot(this.polydium$textureSlots, (String) name, value);
            } else {
                this.polydium$uniformSlots = VulkanDynamicState.setSlot(this.polydium$uniformSlots, (String) name, value);
            }
        }
        return previous;
    }

    @WrapOperation(method = "bindTexture", at = @At(value = "INVOKE", target = "Ljava/util/HashMap;remove(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object polydium$clearSlot(HashMap<Object, Object> map, Object name, Operation<Object> original) {
        Object previous = original.call(map, name);
        if (previous != null) {
            this.polydium$textureSlots = VulkanDynamicState.setSlot(this.polydium$textureSlots, (String) name, null);
        }
        return previous;
    }

    *///?}

    @WrapWithCondition(
            method = {
                    "drawIndexed(IIIII)V",
                    "multiDrawIndexed(Ljava/nio/IntBuffer;III)V",
                    "drawIndexedIndirect(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;I)V",
                    "draw(IIII)V",
                    "multiDraw(Ljava/nio/IntBuffer;III)V",
                    "drawIndirect(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;I)V"
            },
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanRenderPass;pushDescriptors()V")
    )
    private boolean polydium$pushChangedDescriptors(VulkanRenderPass pass) {
        if (!this.anyDescriptorDirty) {
            return false;
        }
        VulkanRenderPipeline pipeline = this.pipeline;
        if (pipeline != null) {
            //? if >= 26.3 {
            boolean changed = VulkanDynamicState.changesDescriptors(this.commandBuffer.address(), pipeline.pipelineLayout(), this.uniforms);
            //?} else {
            /*VulkanBindGroupLayout layout = pipeline.layout();
            boolean changed = VulkanDynamicState.changesDescriptors(this.commandBuffer.address(), pipeline.pipelineLayout(), layout.entries(),
                ((VulkanLayoutSlots) (Object) layout).polydium$slots(), this.polydium$textureSlots, this.polydium$uniformSlots);
            *///?}
            if (changed) {
                return true;
            }
            this.anyDescriptorDirty = false;
            return false;
        }
        VulkanDynamicState.forgetDescriptors();
        return true;
    }
}
//?}
