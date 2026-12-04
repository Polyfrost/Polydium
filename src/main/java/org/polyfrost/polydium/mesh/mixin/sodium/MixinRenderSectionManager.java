/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/mixin/sodium/MixinRenderSectionManager.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.sodium;

import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.MeshWorldRenderer;
import org.polyfrost.polydium.mesh.SodiumSectionMask;
import org.polyfrost.polydium.mesh.sodiumCompat.*;
import net.caffeinemc.mods.sodium.client.render.chunk.*;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.minecraft.client.Minecraft;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
//? if >= 1.21.5 && < 26.1 {
/*import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.caffeinemc.mods.sodium.mixin.core.GlCommandEncoderAccessor;
*///?}
//? if >= 1.21.11 && < 26.1 {
/*import com.mojang.blaze3d.textures.GpuSampler;
import org.polyfrost.polydium.mesh.vk.VkMeshRenderer;
*///?} else if < 1.21.11 {
/*import org.polyfrost.polydium.mesh.gl.GpuSampler;
*///?}
//? if < 26.1 {
/*import org.polyfrost.polydium.mesh.gl.NvidiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import com.llamalad7.mixinextras.sugar.Local;
*///?}
//? if >= 1.21.8 && < 26.1 {
/*import net.caffeinemc.mods.sodium.client.util.FogParameters;
*///?} else if < 1.21.8 {
/*import org.polyfrost.polydium.mesh.gl.FogParameters;
*///?}

@Mixin(value = RenderSectionManager.class, remap = false, priority = 1500)
public class MixinRenderSectionManager implements INvidiumWorldRendererGetter {
    @Shadow @Final private RenderRegionManager regions;
    @Unique private MeshWorldRenderer renderer;
    @Unique private Viewport viewport;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void init(CallbackInfo ci) {
        Nvidium.updateIsEnabled();
        if (Nvidium.IS_ENABLED) {
            if (renderer != null)
                throw new IllegalStateException("Cannot have multiple world renderers");
            renderer = Nvidium.createRenderer();
            if (renderer != null) {
                ((INvidiumWorldRendererSetter)regions).setWorldRenderer(renderer);
                SodiumSectionMask.setSectionManager((RenderSectionManager) (Object) this);
            }
        }
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/executor/ChunkBuilder;<init>(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkVertexType;)V", remap = true), index = 1)
    private ChunkVertexType modifyVertexType(ChunkVertexType vertexType) {
        Nvidium.updateIsEnabled();
        if (Nvidium.IS_ENABLED && !Nvidium.sodiumVertexFormat()) {
            return NvidiumCompactChunkVertex.INSTANCE;
        }
        return vertexType;
    }

    @Inject(method = "destroy", at = @At("TAIL"))
    private void destroy(CallbackInfo ci) {
        if (renderer != null) {
            ((INvidiumWorldRendererSetter)regions).setWorldRenderer(null);
            SodiumSectionMask.setSectionManager(null);
            renderer.delete();
            renderer = null;
        }
    }

    @WrapOperation(method = "onSectionRemoved", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSection;delete()V"))
    private void deleteSection(RenderSection section, Operation<Void> original) {
        if (Nvidium.IS_ENABLED) {
            if (Nvidium.config.region_keep_distance == 32 ||
                    Nvidium.config.region_keep_distance <= Minecraft.getInstance().options.getEffectiveRenderDistance()) {
                renderer.deleteSection(section);
            }
        }
        original.call(section);
    }

    @Inject(method = "getDebugStrings", at = @At("HEAD"), cancellable = true)
    private void redirectDebug(CallbackInfoReturnable<Collection<String>> cir) {
        if (Nvidium.IS_ENABLED) {
            var debugStrings = new ArrayList<String>();
            renderer.addDebugInfo(debugStrings);
            cir.setReturnValue(debugStrings);
            cir.cancel();
        }
    }

    @Inject(method = "getDebugStrings", at = @At("RETURN"), cancellable = true)
    private void addMeshOffReason(CallbackInfoReturnable<Collection<String>> cir) {
        if (!Nvidium.IS_ENABLED && PolydiumToggles.meshTerrain) {
            var debugStrings = new ArrayList<>(cir.getReturnValue());
            debugStrings.add(Nvidium.offReason());
            cir.setReturnValue(debugStrings);
        }
    }

    //? if < 26.1 {
    /*@Inject(method = "update", at = @At("HEAD"))
    private void trackViewport(CallbackInfo ci, @Local(argsOnly = true) Viewport viewport) {
        this.viewport = viewport;
    }

    @Inject(method = "renderLayer", at = @At("HEAD"), cancellable = true)
    *///?}
    //? if >= 1.21.11 && < 26.1 {
    /*public void renderLayer(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, FogParameters fogParameters, GpuSampler terrainSampler, CallbackInfo ci) {
        if (Nvidium.IS_ENABLED && Nvidium.VULKAN) {
            if (VkMeshRenderer.renderLayer(renderer, viewport, pass, matrices, x, y, z, fogParameters, terrainSampler))
                ci.cancel();
            return;
        }
    *///?} else if >= 1.21.8 && < 1.21.11 {
    /*public void renderLayer(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, FogParameters fogParameters, CallbackInfo ci) {
        GpuSampler terrainSampler = GpuSampler.BLOCK;
    *///?} else if < 1.21.8 {
    /*public void renderLayer(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, CallbackInfo ci) {
        GpuSampler terrainSampler = GpuSampler.BLOCK;
        FogParameters fogParameters = FogParameters.current();
    *///?}
    //? if < 26.1 {
    /*    if (Nvidium.IS_ENABLED) {
            ci.cancel();
            if (pass == DefaultTerrainRenderPasses.CUTOUT)
                return;

            //? if < 1.21.8
            /^pass.startDrawing();^/
            //? if >= 1.21.5 {
            RenderTarget target = pass.getTarget();
            GlStateManager._viewport(0, 0, target.getColorTexture().getWidth(0), target.getColorTexture().getHeight(0));
            GlStateManager._glBindFramebuffer(GlConst.GL_FRAMEBUFFER, ((GlTexture) target.getColorTexture()).getFbo(((GlDevice) RenderSystem.getDevice()).directStateAccess(), target.getDepthTexture()));
            ((GlCommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).sodium$applyPipelineState(pass.getPipeline());
            ((GlCommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).sodium$setLastProgram(null);
            //?}

            if (pass == DefaultTerrainRenderPasses.SOLID) {
                ((NvidiumWorldRenderer) renderer).renderFrame(pass, viewport, fogParameters, matrices, x, y, z, terrainSampler);
            } else if (pass == DefaultTerrainRenderPasses.TRANSLUCENT) {
                ((NvidiumWorldRenderer) renderer).renderTranslucent(pass, terrainSampler);
            }
            //? if < 1.21.8
            /^pass.endDrawing();^/
        }
    }
    *///?}

    @Override
    public MeshWorldRenderer getRenderer() {
        return renderer;
    }
}
