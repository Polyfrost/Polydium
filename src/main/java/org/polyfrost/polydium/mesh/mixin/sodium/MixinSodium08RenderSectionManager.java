/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 1.21.11,
 * src/main/java/me/cortex/nvidium/mixin/sodium/MixinRenderSectionManager.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.sodium;

//? if >= 26.1 && < 26.2 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuSampler;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.caffeinemc.mods.sodium.mixin.core.CommandEncoderAccessor;
import net.caffeinemc.mods.sodium.mixin.core.GlCommandEncoderAccessor;
import net.caffeinemc.mods.sodium.mixin.core.GpuDeviceAccessor;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.gl.NvidiumWorldRenderer;
import org.polyfrost.polydium.mesh.mixin.gl.GlDeviceAccessor;
import org.polyfrost.polydium.mesh.sodiumCompat.INvidiumWorldRendererGetter;
import org.polyfrost.polydium.mesh.vk.VkMeshRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderSectionManager.class, remap = false)
public abstract class MixinSodium08RenderSectionManager {
    @Unique private Viewport viewport;

    @Inject(method = "update", at = @At("HEAD"))
    private void trackViewport(CallbackInfo ci, @Local(argsOnly = true) Viewport viewport) {
        this.viewport = viewport;
    }

    @Inject(method = "renderLayer", at = @At("HEAD"), cancellable = true)
    private void renderLayer(ChunkRenderMatrices matrices, TerrainRenderPass pass, double x, double y, double z, FogParameters fogParameters, GpuSampler terrainSampler, CallbackInfo ci) {
        if (!Nvidium.IS_ENABLED)
            return;
        if (Nvidium.VULKAN) {
            if (VkMeshRenderer.renderLayer(((INvidiumWorldRendererGetter) this).getRenderer(), this.viewport, pass, matrices, x, y, z, fogParameters, terrainSampler))
                ci.cancel();
            return;
        }
        ci.cancel();
        if (pass == DefaultTerrainRenderPasses.CUTOUT)
            return;

        RenderTarget target = pass.getTarget();
        GlStateManager._viewport(0, 0, target.getColorTexture().getWidth(0), target.getColorTexture().getHeight(0));
        GlStateManager._glBindFramebuffer(GlConst.GL_FRAMEBUFFER, ((GlTexture) target.getColorTexture()).getFbo(((GlDeviceAccessor) ((GpuDeviceAccessor) RenderSystem.getDevice()).sodium$getBackend()).polydium$directStateAccess(), target.getDepthTexture()));
        ((GlCommandEncoderAccessor) ((CommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).sodium$getBackend()).sodium$applyPipelineState(pass.getPipeline());
        ((GlCommandEncoderAccessor) ((CommandEncoderAccessor) RenderSystem.getDevice().createCommandEncoder()).sodium$getBackend()).sodium$setLastProgram(null);

        NvidiumWorldRenderer renderer = (NvidiumWorldRenderer) ((INvidiumWorldRendererGetter) this).getRenderer();
        if (pass == DefaultTerrainRenderPasses.SOLID) {
            renderer.renderFrame(pass, viewport, fogParameters, matrices, x, y, z, terrainSampler);
        } else if (pass == DefaultTerrainRenderPasses.TRANSLUCENT) {
            renderer.renderTranslucent(pass, terrainSampler);
        }
    }
}
*///?}
