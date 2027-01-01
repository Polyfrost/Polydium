package org.polyfrost.polydium.mixin.client.perf.opengl;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.opengl.VertexArrayCache;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.Uniform;
import org.lwjgl.opengl.GL20C;
import org.polyfrost.polydium.client.perf.GlPassDirty;
import org.polyfrost.polydium.client.perf.SodiumGlIndirect;
import org.polyfrost.polydium.compat.Mods;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlDrawSetupDedup {
    @Unique
    private static final boolean polydium$IRIS = Mods.loaded("iris");

    @Shadow
    private GlProgram lastProgram;
    @Shadow
    private VertexArrayCache.VertexArray lastVertexArray;

    @Unique
    private @Nullable GlProgram polydium$programBefore;
    @Unique
    private @Nullable GlProgram polydium$texturesProgram;
    @Unique
    private @Nullable Map<?, ?> polydium$textures;
    @Unique
    private @Nullable Set<?> polydium$passDirty;
    @Unique
    private boolean polydium$drawBuffersDone;
    @Unique
    private boolean polydium$scissorSet;
    @Unique
    private int polydium$scissorX;
    @Unique
    private int polydium$scissorY;
    @Unique
    private int polydium$scissorWidth;
    @Unique
    private int polydium$scissorHeight;
    @Unique
    private @Nullable Object polydium$indexArray;
    @Unique
    private int polydium$indexHandle;
    @Unique
    private boolean polydium$sodiumBatch;
    @Unique
    private boolean polydium$lastSodiumBatch;
    @Unique
    private @Nullable Set<?> polydium$sodiumIndexPass;
    @Unique
    private @Nullable Object polydium$sodiumIndexArray;
    @Unique
    private int polydium$sodiumIndexHandle;

    @Inject(method = "createRenderPass", at = @At("HEAD"))
    private void polydium$resetPassState(CallbackInfoReturnable<?> cir) {
        polydium$passDirty = null;
        polydium$drawBuffersDone = false;
        polydium$scissorSet = false;
        polydium$sodiumIndexPass = null;
    }

    @Inject(method = "trySetup", at = @At("HEAD"))
    private void polydium$captureProgram(CallbackInfoReturnable<Boolean> cir) {
        polydium$programBefore = lastProgram;
        polydium$sodiumBatch = SodiumGlIndirect.batchDrawing;
        SodiumGlIndirect.batchDrawing = false;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlProgram;getUniforms()Ljava/util/Map;", ordinal = 1))
    private Map<?, ?> polydium$skipCleanUniforms(GlProgram program, Operation<Map<?, ?>> original) {
        Set<?> dirty = polydium$passDirty;
        if (dirty != null && dirty == GlPassDirty.drawing && dirty.isEmpty() && program == polydium$programBefore) {
            if (polydium$sodiumBatch && polydium$lastSodiumBatch) {
                return Map.of();
            }

            return polydium$texturesOf(program, original);
        }

        return original.call(program);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Unique
    private Map<?, ?> polydium$texturesOf(GlProgram program, Operation<Map<?, ?>> original) {
        Map<?, ?> known = polydium$textures;
        if (known != null && program == polydium$texturesProgram) {
            return known;
        }

        Map<Object, Object> textures = new HashMap<>();
        for (Map.Entry<?, ?> entry : original.call(program).entrySet()) {
            if (!(entry.getValue() instanceof Uniform.Ubo)) {
                textures.put(entry.getKey(), entry.getValue());
            }
        }

        polydium$textures = textures;
        polydium$texturesProgram = program;
        return textures;
    }

    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Ljava/util/Set;clear()V"))
    private void polydium$trackDirtySet(Set<?> dirty, Operation<Void> original) {
        polydium$passDirty = dirty;
        polydium$lastSodiumBatch = polydium$sodiumBatch;
        original.call(dirty);
    }

    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V"))
    private void polydium$inline$drawBuffersOnce(int[] buffers, Operation<Void> original) {
        if (polydium$IRIS || !polydium$drawBuffersDone) {
            polydium$drawBuffersDone = true;
            long padded = polydium$IRIS ? 0L : PaddedDrawBuffers.fill(buffers);
            if (padded == 0L)
                original.call((Object) buffers);
            else
                GL20C.nglDrawBuffers(buffers.length, padded);
        }
    }

    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_scissorBox(IIII)V"))
    private void polydium$inline$scissorIfChanged(int x, int y, int width, int height, Operation<Void> original) {
        if (polydium$scissorSet && x == polydium$scissorX && y == polydium$scissorY && width == polydium$scissorWidth && height == polydium$scissorHeight) {
            return;
        }

        polydium$scissorSet = true;
        polydium$scissorX = x;
        polydium$scissorY = y;
        polydium$scissorWidth = width;
        polydium$scissorHeight = height;
        original.call(x, y, width, height);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = {"executeDraws", "executeDrawIndirect"}, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindBuffer(II)V"))
    private void polydium$bindSodiumIndexIfChanged(int target, int handle, Operation<Void> original) {
        if (target == 34963) {
            if (!polydium$sodiumBatch) {
                polydium$sodiumIndexPass = null;
            } else if (polydium$sodiumIndexPass != null && polydium$sodiumIndexPass == GlPassDirty.drawing && polydium$sodiumIndexArray == lastVertexArray && polydium$sodiumIndexHandle == handle) {
                return;
            } else {
                polydium$sodiumIndexPass = GlPassDirty.drawing;
                polydium$sodiumIndexArray = lastVertexArray;
                polydium$sodiumIndexHandle = handle;
            }
        }

        original.call(target, handle);
    }

    @Inject(method = {"executeDraw", "executeDrawMultiple"}, at = @At("HEAD"))
    private void polydium$resetIndexBinding(CallbackInfo ci) {
        polydium$indexHandle = -1;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "drawFromBuffers", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindBuffer(II)V"))
    private void polydium$inline$bindIndexIfChanged(int target, int handle, Operation<Void> original) {
        polydium$sodiumIndexPass = null;
        if (handle == polydium$indexHandle && lastVertexArray == polydium$indexArray) {
            return;
        }

        polydium$indexArray = lastVertexArray;
        polydium$indexHandle = handle;
        original.call(target, handle);
    }
}
*///?} else if >= 1.21.8 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.opengl.VertexArrayCache;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.Uniform;
import org.polyfrost.polydium.client.perf.GlPassDirty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlDrawSetupDedup {
    @Shadow
    private GlProgram lastProgram;

    @Unique
    private @Nullable GlProgram polydium$programBefore;
    @Unique
    private @Nullable GlProgram polydium$texturesProgram;
    @Unique
    private @Nullable Map<?, ?> polydium$textures;
    @Unique
    private @Nullable Set<?> polydium$passDirty;
    @Unique
    private boolean polydium$scissorSet;
    @Unique
    private int polydium$scissorX;
    @Unique
    private int polydium$scissorY;
    @Unique
    private int polydium$scissorWidth;
    @Unique
    private int polydium$scissorHeight;
    @Unique
    private @Nullable VertexFormat polydium$vertexFormat;
    @Unique
    private @Nullable GlBuffer polydium$vertexBuffer;
    @Unique
    private int polydium$indexHandle;

    @Inject(method = "createRenderPass*", at = @At("HEAD"))
    private void polydium$resetPassState(CallbackInfoReturnable<?> cir) {
        polydium$passDirty = null;
        polydium$scissorSet = false;
    }

    @Inject(method = "trySetup", at = @At("HEAD"))
    private void polydium$captureProgram(CallbackInfoReturnable<Boolean> cir) {
        polydium$programBefore = lastProgram;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlProgram;getUniforms()Ljava/util/Map;", ordinal = 1))
    private Map<?, ?> polydium$skipCleanUniforms(GlProgram program, Operation<Map<?, ?>> original) {
        Set<?> dirty = polydium$passDirty;
        if (dirty != null && dirty == GlPassDirty.drawing && dirty.isEmpty() && program == polydium$programBefore) {
            return polydium$texturesOf(program, original);
        }

        return original.call(program);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Unique
    private Map<?, ?> polydium$texturesOf(GlProgram program, Operation<Map<?, ?>> original) {
        Map<?, ?> known = polydium$textures;
        if (known != null && program == polydium$texturesProgram) {
            return known;
        }

        Map<Object, Object> textures = new HashMap<>();
        for (Map.Entry<?, ?> entry : original.call(program).entrySet()) {
            if (!(entry.getValue() instanceof Uniform.Ubo)) {
                textures.put(entry.getKey(), entry.getValue());
            }
        }

        polydium$textures = textures;
        polydium$texturesProgram = program;
        return textures;
    }

    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Ljava/util/Set;clear()V"))
    private void polydium$trackDirtySet(Set<?> dirty, Operation<Void> original) {
        polydium$passDirty = dirty;
        original.call(dirty);
    }

    @WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_scissorBox(IIII)V"))
    private void polydium$inline$scissorIfChanged(int x, int y, int width, int height, Operation<Void> original) {
        if (polydium$scissorSet && x == polydium$scissorX && y == polydium$scissorY && width == polydium$scissorWidth && height == polydium$scissorHeight) {
            return;
        }

        polydium$scissorSet = true;
        polydium$scissorX = x;
        polydium$scissorY = y;
        polydium$scissorWidth = width;
        polydium$scissorHeight = height;
        original.call(x, y, width, height);
    }

    @Inject(method = {"executeDraw", "executeDrawMultiple"}, at = @At("HEAD"))
    private void polydium$resetDrawBindings(CallbackInfo ci) {
        polydium$vertexFormat = null;
        polydium$indexHandle = -1;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "drawFromBuffers", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/VertexArrayCache;bindVertexArray(Lcom/mojang/blaze3d/vertex/VertexFormat;Lcom/mojang/renderpearl/backend/opengl/GlBuffer;)V"))
    private void polydium$inline$bindVertexArrayIfChanged(VertexArrayCache cache, VertexFormat format, GlBuffer buffer, Operation<Void> original) {
        if (format == polydium$vertexFormat && buffer == polydium$vertexBuffer) {
            return;
        }

        polydium$vertexFormat = format;
        polydium$vertexBuffer = buffer;
        original.call(cache, format, buffer);
    }

    @WrapOperation(method = "drawFromBuffers", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindBuffer(II)V"))
    private void polydium$inline$bindIndexIfChanged(int target, int handle, Operation<Void> original) {
        if (handle == polydium$indexHandle) {
            return;
        }

        polydium$indexHandle = handle;
        original.call(target, handle);
    }
}
*///?}
