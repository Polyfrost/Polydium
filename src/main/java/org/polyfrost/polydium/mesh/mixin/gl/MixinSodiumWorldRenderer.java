/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/mixin/sodium/MixinSodiumWorldRenderer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.gl;

//? if >= 26.1 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
//?}
//? if >= 26.3
import com.mojang.renderpearl.frontend.FrontendRenderPass;
//? if >= 26.2
import org.polyfrost.polydium.mesh.mixin.gl.FrontendRenderPassAccessor;
//? if >= 26.1
import org.polyfrost.polydium.mesh.vk.VkMeshRenderer;
//? if >= 26.2 && < 26.3
/*import org.polyfrost.polydium.mesh.SodiumSectionMask;*/
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.MeshWorldRenderer;
import org.polyfrost.polydium.mesh.gl.NvidiumWorldRenderer;
//? if >= 26.2 {
import org.polyfrost.polydium.mesh.mixin.gl.FrontendCommandEncoderAccessor;
import org.polyfrost.polydium.mesh.mixin.gl.GlCommandEncoderAccessor;
//?} else if >= 26.1 {
/*import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.mixin.core.CommandEncoderAccessor;
import net.caffeinemc.mods.sodium.mixin.core.GlCommandEncoderAccessor;
import net.caffeinemc.mods.sodium.mixin.core.GpuDeviceAccessor;
*///?}
import org.polyfrost.polydium.mesh.sodiumCompat.INvidiumWorldRendererGetter;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
//? if >= 1.21.8
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Camera;
//? if >= 26.3 {
import net.minecraft.client.renderer.oit.OitStage;
//?} else if >= 26.2 {
/*import java.util.Optional;
import java.util.OptionalDouble;
*///?}
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL33C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SodiumWorldRenderer.class, remap = false)
public abstract class MixinSodiumWorldRenderer implements INvidiumWorldRendererGetter {
    @Shadow
    private RenderSectionManager renderSectionManager;
    @Unique
    private Viewport viewport;

    @Override
    public MeshWorldRenderer getRenderer() {
        if (Nvidium.IS_ENABLED) {
            return ((INvidiumWorldRendererGetter) renderSectionManager).getRenderer();
        } else {
            return null;
        }
    }

    //? if >= 26.1 {
    @Inject(method = "setupTerrain", at = @At(value = "HEAD"))
    public void trackViewport(Camera camera, Viewport viewport, FogParameters fogParameters, boolean spectator, boolean updateChunksImmediately, Matrix4f cullMatrix, CallbackInfo ci) {
        this.viewport = viewport;
    }

    @Inject(method = "renderLayer", at = @At(value = "HEAD"), cancellable = true)
    //? if >= 26.3 {
    public void renderLayer(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, FogParameters fogParameters, GpuSampler terrainSampler, RenderPass renderPass, OitStage stage, CallbackInfo ci) {
    //?} else if >= 26.2 {
    /*public void renderLayer(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, FogParameters fogParameters, GpuSampler terrainSampler, CallbackInfo ci) {
    *///?} else {
    /*public void renderLayer(CommandList commandList, ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, FogParameters fogParameters, GpuSampler terrainSampler, CallbackInfo ci) {
    *///?}
        //? if >= 26.2 {
        if (Nvidium.IS_ENABLED && Nvidium.VULKAN) {
            if (pass != DefaultTerrainRenderPasses.TRANSLUCENT) {
                ci.cancel();
                if (pass == DefaultTerrainRenderPasses.SOLID && this.getRenderer() instanceof VkMeshRenderer renderer) {
                    //? if >= 26.3 {
                    renderer.draw((FrontendRenderPassAccessor) renderPass, pass, fogParameters, terrainSampler);
                    //?} else {
                    /*
                    SodiumSectionMask.cull(matrices, x, y, z);
                    renderer.prepare(this.viewport, matrices, x, y, z);
                    try (RenderPass target = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Polydium mesh terrain",
                            pass.getTarget().getColorTextureView(), Optional.empty(), pass.getTarget().getDepthTextureView(), OptionalDouble.empty())) {
                        renderer.draw((FrontendRenderPassAccessor) target, pass, fogParameters, terrainSampler);
                    }
                    *///?}
                }
            }
            return;
        }
        //?} else {
        /*if (Nvidium.IS_ENABLED && Nvidium.VULKAN) {
            if (VkMeshRenderer.renderLayer(this.getRenderer(), this.viewport, pass, matrices, x, y, z, fogParameters, terrainSampler))
                ci.cancel();
            return;
        }
        *///?}
        if (Nvidium.IS_ENABLED) {
            ci.cancel();
            if (pass == DefaultTerrainRenderPasses.CUTOUT)
                return;

            //? if >= 26.2 && < 26.3 {
            /*try (RenderPass ignored = RenderSystem.getDevice()
                    .createCommandEncoder()
                    .createRenderPass(
                            () -> "Nvidium Terrain",
                            pass.getTarget().getColorTextureView(),
                            Optional.empty(),
                            pass.getTarget().getDepthTextureView(),
                            OptionalDouble.empty()
                    )) {
            *///?}
            //? if >= 26.2 {
            ((GlCommandEncoderAccessor)
                    ((FrontendCommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder())
                            .nvidium$getBackend())
                    .nvidium$setLastProgram(null);

            GlStateManager._disableScissorTest();
            GlStateManager._enableCull();
            GlStateManager._enableDepthTest();
            GlStateManager._depthFunc(GL33C.GL_GEQUAL);
            GlStateManager._colorMask(0, 15);
            GlStateManager._depthMask(true);
            //?} else {
            /*RenderTarget target = pass.getTarget();
            GlStateManager._viewport(0, 0, target.getColorTexture().getWidth(0), target.getColorTexture().getHeight(0));
            GlStateManager._glBindFramebuffer(GlConst.GL_FRAMEBUFFER, ((GlTexture) target.getColorTexture()).getFbo(((GlDeviceAccessor) ((GpuDeviceAccessor) RenderSystem.getDevice()).sodium$getBackend()).polydium$directStateAccess(), target.getDepthTexture()));
            ((GlCommandEncoderAccessor) ((CommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).sodium$getBackend()).sodium$applyPipelineState(pass.getPipeline());
            ((GlCommandEncoderAccessor) ((CommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).sodium$getBackend()).sodium$setLastProgram(null);
            *///?}

            if (pass == DefaultTerrainRenderPasses.SOLID) {
                //? if >= 26.2
                GlStateManager._disableBlend(0);
                ((NvidiumWorldRenderer) this.getRenderer()).renderFrame(pass, viewport, fogParameters, matrices, x, y, z, terrainSampler);
            } else if (pass == DefaultTerrainRenderPasses.TRANSLUCENT) {
                //? if >= 26.3 {
                ((NvidiumWorldRenderer) this.getRenderer()).renderTranslucent(pass, (FrontendRenderPass) renderPass, terrainSampler, stage);
                //?} else if >= 26.2 {
                /*((NvidiumWorldRenderer) this.getRenderer()).renderTranslucent(pass, terrainSampler);
                GlStateManager._disableBlend(0);
                *///?} else {
                /*((NvidiumWorldRenderer) this.getRenderer()).renderTranslucent(pass, terrainSampler);
                *///?}
            }
            //? if >= 26.2 && < 26.3
            /*}*/
        }
    }
    //?}

    //? if >= 26.3 {
    @Inject(method = "prepareChunkRendering", at = @At("TAIL"))
    private void polydium$prepareMeshTerrain(ChunkRenderMatrices matrices, double x, double y, double z, CallbackInfo ci) {
        if (Nvidium.IS_ENABLED && Nvidium.VULKAN && this.getRenderer() instanceof VkMeshRenderer renderer)
            renderer.prepare(this.viewport, matrices, x, y, z);
    }
    //?}
}
