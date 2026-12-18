/*
 * Texture binding copied from Nvidium (https://github.com/MCRcortex/nvidium), branches 26.3 and 1.21.5,
 * src/main/java/me/cortex/nvidium/renderers/PrimaryTerrainRasterizer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl.renderers;

import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 1.21.5 {
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.backend.opengl.GlTexture;
//?} else
/*import com.mojang.blaze3d.platform.GlStateManager;*/
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL33C;
//? if >= 1.21.11 {
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.backend.opengl.GlSampler;
//?} else
/*import org.polyfrost.polydium.mesh.gl.GpuSampler;*/
//? if >= 1.21.8 {
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
//?} else {
/*import net.caffeinemc.mods.sodium.client.util.TextureUtil;
*///?}
//? if >= 1.21.5 && < 1.21.8
/*import com.mojang.blaze3d.textures.GpuTexture;*/

final class TerrainTextures {
    private TerrainTextures() {
    }

    //? if >= 1.21.8 {
    static void setTexture(GpuTextureView texView, int bindingPoint, GpuSampler sampler) {
        GlTexture tex = (GlTexture) texView.texture();
        GlStateManager._activeTexture(GL32C.GL_TEXTURE0 + bindingPoint);
        GlStateManager._bindTexture(tex.glId());
        GlStateManager._texParameter(GL32C.GL_TEXTURE_2D, GL32C.GL_TEXTURE_BASE_LEVEL, texView.baseMipLevel());
        GlStateManager._texParameter(GL32C.GL_TEXTURE_2D, GL32C.GL_TEXTURE_MAX_LEVEL, texView.baseMipLevel() + texView.mipLevels() - 1);
        //? if >= 1.21.11 {
        GL33C.glBindSampler(bindingPoint, ((GlSampler) sampler).getId());
        //?} else
        /*GL33C.glBindSampler(bindingPoint, sampler.getId());*/
    }

    static void bindBlock(TerrainRenderPass pass, GpuSampler sampler) {
        setTexture(pass.getAtlas(), 0, sampler);
    }

    static void bindLight() {
        //? if >= 26.1 {
        GpuTextureView light = Minecraft.getInstance().gameRenderer.lightmap();
        //?} else
        /*GpuTextureView light = Minecraft.getInstance().gameRenderer.lightTexture().getTextureView();*/
        //? if >= 1.21.11 {
        setTexture(light, 1, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        //?} else
        /*setTexture(light, 1, GpuSampler.LIGHT);*/
    }
    //?} else {
    /*static void bindBlock(TerrainRenderPass pass, GpuSampler sampler) {
        setTexture(TextureUtil.getBlockTextureId(), 0, sampler);
    }

    static void bindLight() {
        setTexture(TextureUtil.getLightTextureId(), 1, GpuSampler.LIGHT);
    }

    //? if >= 1.21.5 {
    private static void setTexture(GpuTexture texture, int bindingPoint, GpuSampler sampler) {
        GlTexture tex = (GlTexture) texture;
        GlStateManager._activeTexture(GL32C.GL_TEXTURE0 + bindingPoint);
        GlStateManager._bindTexture(tex.glId());
        tex.flushModeChanges();
        GL33C.glBindSampler(bindingPoint, sampler.getId());
    }
    //?} else {
    /^private static void setTexture(int textureId, int bindingPoint, GpuSampler sampler) {
        GlStateManager._activeTexture(GL32C.GL_TEXTURE0 + bindingPoint);
        GlStateManager._bindTexture(textureId);
        GL33C.glBindSampler(bindingPoint, sampler.getId());
    }
    ^///?}
    *///?}
}
