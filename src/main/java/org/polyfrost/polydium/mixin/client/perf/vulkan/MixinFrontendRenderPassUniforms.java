package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.8 {
//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import com.mojang.renderpearl.frontend.FrontendRenderPipeline;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.PipelineUniforms;
import org.polyfrost.polydium.client.perf.TextureList;
import org.polyfrost.polydium.client.perf.VulkanPassPool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.function.BiConsumer;
//?} else if >= 26.2 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Set;
*///?} else {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.Set;
*///?}

//? if >= 26.3 {
@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(FrontendRenderPass.class)
public abstract class MixinFrontendRenderPassUniforms implements TextureList.Binder {
    @Unique
    private static long polydium$passes;

    @Shadow
    @Final
    private RenderPassBackend backend;

    @Shadow
    private FrontendRenderPipeline boundPipeline;

    @Shadow
    @Final
    protected HashMap<String, Object> uniforms;

    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private boolean constantsPushed;

    @Shadow
    private boolean isClosed;

    @Shadow
    private void setUniform(String name, Object value) {
    }

    @Unique
    private long polydium$pass;

    @Unique
    private boolean polydium$sameValue;

    @Unique
    private byte polydium$backendKind;

    @Unique
    private boolean polydium$settingPipeline;

    @Unique
    private @Nullable CompiledRenderPipeline polydium$requestedPipeline;

    @Unique
    private boolean polydium$tracksBackend() {
        byte kind = this.polydium$backendKind;
        if (kind == 0) {
            boolean tracked = this.backend instanceof VulkanRenderPass
                    || ("com.mojang.renderpearl.backend.opengl.GlRenderPass".equals(this.backend.getClass().getName()) && !IrisShaders.packInUse());
            kind = this.polydium$backendKind = (byte) (tracked ? 1 : 2);
        }
        return kind == 1;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Override
    public boolean polydium$bindTexture(String name, TextureViewAndSampler binding) {
        if (!this.polydium$tracksBackend()) {
            return false;
        }
        if (this.uniforms.get(name) != binding) {
            this.setUniform(name, (Object) binding);
        }
        return true;
    }

    @Unique
    private long polydium$pass() {
        if (this.polydium$pass == 0L) {
            this.polydium$pass = ++polydium$passes;
        }
        return this.polydium$pass;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @AllowInjector.OriginalCall(reason = "Flags the binding in try/finally around the original")
    @WrapMethod(method = "setPipeline")
    private void polydium$inline$skipRebind(CompiledRenderPipeline pipeline, Operation<Void> original) {
        boolean tracked = this.polydium$tracksBackend();
        //? if >= 26.4 {
        // nextSubpass unbinds the pipeline, so the next subpass binds it again
        if (tracked && pipeline != null && pipeline == this.polydium$requestedPipeline && pipeline == this.boundPipeline) {
        //?} else
        //if (tracked && pipeline != null && pipeline == this.polydium$requestedPipeline) {
            this.constantsPushed = false;
            return;
        }
        this.polydium$requestedPipeline = null;
        this.polydium$settingPipeline = true;
        try {
            original.call(pipeline);
        } finally {
            this.polydium$settingPipeline = false;
        }
        this.polydium$requestedPipeline = pipeline;
        if (tracked && pipeline == this.boundPipeline) {
            ((PipelineUniforms) pipeline).polydium$validatedPass(this.polydium$pass());
        }
    }

    //? if < 26.4 {
    /*// ordinal 2 is the attachment loop bound; returning 0 skips re-validating a pipeline already checked in this pass
    @ModifyExpressionValue(method = "setPipeline", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", ordinal = 2))
    private int polydium$skipValidatedAttachments(int attachments, CompiledRenderPipeline pipeline) {
        return this.polydium$tracksBackend() && ((PipelineUniforms) pipeline).polydium$validatedPass() == this.polydium$pass() ? 0 : attachments;
    }
    *///?}

    @SuppressWarnings("NonApiType") // matches the concrete type the target or pool hands over
    @WrapOperation(method = "setPipeline", at = @At(value = "INVOKE", target = "Ljava/util/HashMap;forEach(Ljava/util/function/BiConsumer;)V"))
    private void polydium$applyPipelineUniforms(HashMap<String, Object> uniforms, BiConsumer<String, Object> action, Operation<Void> original,
            CompiledRenderPipeline pipeline) {
        if (!this.polydium$tracksBackend()) {
            original.call(uniforms, action);
            return;
        }
        if (this.isClosed) {
            return;
        }
        PipelineUniforms layout = (PipelineUniforms) pipeline;
        String[] names = layout.polydium$uniformNames();
        int[] slots = layout.polydium$uniformSlots();
        for (int i = 0; i < names.length; i++) {
            Object value = uniforms.get(names[i]);
            if (value != null) {
                this.backend.setUniform(slots[i], value);
            }
        }
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(
            method = "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)V",
            at = @At(value = "NEW", target = "(Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)Lcom/mojang/renderpearl/util/TextureViewAndSampler;")
    )
    private TextureViewAndSampler polydium$reuseBoundTexture(GpuTextureView textureView, GpuSampler sampler, Operation<TextureViewAndSampler> original,
            String name) {
        if (!this.polydium$tracksBackend()) {
            return original.call(textureView, sampler);
        }
        if (this.uniforms.get(name) instanceof TextureViewAndSampler bound && bound.view() == textureView && bound.sampler() == sampler) {
            return bound;
        }
        Object shared = VulkanPassPool.binding(textureView, sampler);
        if (shared != null) {
            return (TextureViewAndSampler) shared;
        }
        TextureViewAndSampler created = original.call(textureView, sampler);
        VulkanPassPool.remember(created);
        return created;
    }

    @ModifyExpressionValue(
            method = "setUniform(Ljava/lang/String;Ljava/lang/Object;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/HashMap;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
    )
    private Object polydium$compareWithPrevious(Object previous, String name, Object value) {
        this.polydium$sameValue = !this.polydium$settingPipeline && value.equals(previous) && this.polydium$tracksBackend();
        return previous;
    }

    @WrapWithCondition(
            method = "setUniform(Ljava/lang/String;Ljava/lang/Object;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/RenderPassBackend;setUniform(ILjava/lang/Object;)V")
    )
    private boolean polydium$storeChangedUniform(RenderPassBackend backend, int index, Object value) {
        boolean same = this.polydium$sameValue;
        this.polydium$sameValue = false;
        return value == null || !same;
    }
}
//?} else if >= 26.2 {
/*@Mixin(targets = {"com.mojang.renderpearl.backend.vulkan.VulkanRenderPass", "com.mojang.renderpearl.backend.opengl.GlRenderPass"})
public abstract class MixinFrontendRenderPassUniforms {
    @Unique
    private boolean polydium$sameValue;

    @Unique
    private @Nullable RenderPipeline polydium$pipeline;

    @Unique
    private boolean polydium$samePipeline;

    @WrapOperation(
        method = {
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
            "bindTexture"
        },
        at = @At(value = "INVOKE", target = "Ljava/util/HashMap;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
    )
    @SuppressWarnings("NonApiType") // the wrapped call's receiver is a HashMap
    private Object polydium$compareWithPrevious(HashMap<Object, Object> map, Object name, Object value, Operation<Object> original) {
        Object previous = original.call(map, name, value);
        this.polydium$sameValue = value.equals(previous);
        return previous;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Inject(method = "setPipeline", at = @At("HEAD"))
    private void polydium$compareWithBound(RenderPipeline pipeline, CallbackInfo ci) {
        this.polydium$samePipeline = pipeline == this.polydium$pipeline;
        this.polydium$pipeline = pipeline;
    }

    @WrapWithCondition(
        method = "setPipeline",
        at = @At(value = "FIELD", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanRenderPass;anyDescriptorDirty:Z", opcode = Opcodes.PUTFIELD),
        require = 0
    )
    private boolean polydium$markChangedPipeline(VulkanRenderPass pass, boolean dirty) {
        return !this.polydium$samePipeline;
    }

    @WrapWithCondition(
        method = {
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
            "bindTexture"
        },
        at = @At(value = "FIELD", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanRenderPass;anyDescriptorDirty:Z", opcode = Opcodes.PUTFIELD),
        require = 0
    )
    private boolean polydium$markChangedDescriptor(VulkanRenderPass pass, boolean dirty) {
        boolean same = this.polydium$sameValue;
        this.polydium$sameValue = false;
        return !same;
    }

    @WrapOperation(
        method = {
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
            "bindTexture"
        },
        at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z"),
        require = 0
    )
    private boolean polydium$markChangedUniform(Set<Object> dirty, Object name, Operation<Boolean> original) {
        boolean same = this.polydium$sameValue;
        this.polydium$sameValue = false;
        return !same && original.call(dirty, name);
    }
}
*///?} else {
/*@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlRenderPass")
public abstract class MixinFrontendRenderPassUniforms {
    @Unique
    private boolean polydium$sameValue;

    @WrapOperation(
        method = {
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
"bindTexture"
        },
        at = @At(value = "INVOKE", target = "Ljava/util/HashMap;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
    )
    @SuppressWarnings("NonApiType") // the wrapped call's receiver is a HashMap
    private Object polydium$compareWithPrevious(HashMap<Object, Object> map, Object name, Object value, Operation<Object> original) {
        Object previous = original.call(map, name, value);
        this.polydium$sameValue = value.equals(previous);
        return previous;
    }

    @WrapOperation(
        method = {
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
            "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
"bindTexture"
        },
        at = @At(value = "INVOKE", target = "Ljava/util/Set;add(Ljava/lang/Object;)Z")
    )
    private boolean polydium$markChangedUniform(Set<Object> dirty, Object name, Operation<Boolean> original) {
        boolean same = this.polydium$sameValue;
        this.polydium$sameValue = false;
        return !same && original.call(dirty, name);
    }
}
*///?}
//?}
