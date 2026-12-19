/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/renderers/TranslucentTerrainRasterizer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
//~ identifier
package org.polyfrost.polydium.mesh.gl.renderers;

//? if >= 1.21.11 {
import com.mojang.renderpearl.api.textures.GpuSampler;
//?} else
/*import org.polyfrost.polydium.mesh.gl.GpuSampler;*/
//? if >= 1.21.5 {
import com.mojang.renderpearl.backend.opengl.GlStateManager;
//?} else
/*import com.mojang.blaze3d.platform.GlStateManager;*/
//? if >= 26.3 {
import com.mojang.renderpearl.frontend.FrontendRenderPass;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import org.polyfrost.polydium.mesh.mixin.gl.FrontendRenderPassAccessor;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.oit.OitStage;
//?}
import org.polyfrost.polydium.mesh.gl.shader.Shader;
import org.polyfrost.polydium.mesh.sodiumCompat.ShaderLoader;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
//? if >= 1.21.4 {
import net.minecraft.client.renderer.ShaderDefines;
//?} else
/*import org.polyfrost.polydium.mesh.util.ShaderDefines;*/
import net.minecraft.resources.Identifier;
import org.lwjgl.opengl.*;

import static org.polyfrost.polydium.mesh.gl.RenderPipeline.GL_DRAW_INDIRECT_ADDRESS_NV;
import static org.polyfrost.polydium.mesh.gl.shader.ShaderType.*;
import static org.lwjgl.opengl.NVMeshShader.glMultiDrawMeshTasksIndirectNV;
import static org.lwjgl.opengl.NVVertexBufferUnifiedMemory.glBufferAddressRangeNV;

public class TranslucentTerrainRasterizer extends Phase {
    private final Shader shader = Shader.make()
            .addSource(TASK, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/task.glsl")))
            .addSource(MESH, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/mesh.glsl")))
            .addSource(FRAGMENT, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/frag.frag"),
                    ShaderDefines.builder()
                            .define("TRANSLUCENT_PASS")
                            .define("ALPHA_CUTOUT", 0.01f)
            ))
            .compile();

    //? if >= 26.3 {
    private final Shader[] oitShaders = new Shader[] {
            Shader.make()
                    .addSource(TASK, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/task.glsl")))
                    .addSource(MESH, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/mesh.glsl")))
                    .addSource(FRAGMENT, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/frag.frag"),
                            ShaderDefines.builder()
                                    .define("TRANSLUCENT_PASS")
                                    .define("ALPHA_CUTOUT", 0.01f)
                                    .define("OIT")
                                    .define("OIT_WAVELET_RANK", 2)
                                    .define("OIT_COEFF_COUNT", LevelRenderer.OIT_COEFFICIENT_COUNT)
                                    .define("OIT_COEFF_ATTACHMENT_COUNT", LevelRenderer.OIT_TRANSMITTANCE_TARGET_COUNT)
                                    .define("OIT_ALPHA_ONLY")
                                    .define("OIT_DEPTH_BOUNDS")
                    ))
                    .compile(),
            Shader.make()
                    .addSource(TASK, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/task.glsl")))
                    .addSource(MESH, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/mesh.glsl")))
                    .addSource(FRAGMENT, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/frag.frag"),
                            ShaderDefines.builder()
                                    .define("TRANSLUCENT_PASS")
                                    .define("ALPHA_CUTOUT", 0.01f)
                                    .define("OIT")
                                    .define("OIT_WAVELET_RANK", 2)
                                    .define("OIT_COEFF_COUNT", LevelRenderer.OIT_COEFFICIENT_COUNT)
                                    .define("OIT_COEFF_ATTACHMENT_COUNT", LevelRenderer.OIT_TRANSMITTANCE_TARGET_COUNT)
                                    .define("OIT_ALPHA_ONLY")
                                    .define("OIT_TRANSMITTANCE")
                    ))
                    .compile(),
            Shader.make()
                    .addSource(TASK, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/task.glsl")))
                    .addSource(MESH, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/translucent/mesh.glsl")))
                    .addSource(FRAGMENT, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/frag.frag"),
                            ShaderDefines.builder()
                                    .define("TRANSLUCENT_PASS")
                                    .define("ALPHA_CUTOUT", 0.01f)
                                    .define("OIT")
                                    .define("OIT_WAVELET_RANK", 2)
                                    .define("OIT_COEFF_COUNT", LevelRenderer.OIT_COEFFICIENT_COUNT)
                                    .define("OIT_COEFF_ATTACHMENT_COUNT", LevelRenderer.OIT_TRANSMITTANCE_TARGET_COUNT)
                                    .define("OIT_ACCUMULATE")
                    ))
                    .compile()
    };
    //?}

    public TranslucentTerrainRasterizer() {
    }

    //? if >= 26.3 {
    private static void linkRenderpearlSampler(FrontendRenderPass renderPass, int programId, String name, int bindingPoint) {
        TextureViewAndSampler texViewAndSampler = (TextureViewAndSampler)((FrontendRenderPassAccessor)renderPass).nvidium$getUniforms().get(name);
        TerrainTextures.setTexture(texViewAndSampler.view(), bindingPoint, texViewAndSampler.sampler());

        int location = GL20C.glGetUniformLocation(programId, name);
        GL41C.glProgramUniform1i(programId, location, bindingPoint);
    }
    //?}

    //? if >= 26.3 {
    public void raster(TerrainRenderPass pass, FrontendRenderPass renderPass, int regionCount, long commandAddr, GpuSampler terrainSampler, OitStage stage) {
    //?} else {
    /*public void raster(TerrainRenderPass pass, int regionCount, long commandAddr, GpuSampler terrainSampler) {
    *///?}
        TerrainTextures.bindBlock(pass, terrainSampler);

        //? if >= 26.3
        if (stage == null) {
            shader.bind();
            //? if >= 26.2 {
            GlStateManager._enableBlend(0);
            GlStateManager._blendFuncSeparate(GL33C.GL_SRC_ALPHA, GL33C.GL_ONE_MINUS_SRC_ALPHA, GL33C.GL_ONE, GL33C.GL_ONE_MINUS_SRC_ALPHA);
            //?}
            TerrainTextures.bindLight();
        //? if >= 26.3 {
        } else {
            Shader oitShader = oitShaders[stage.ordinal()];
            oitShader.bind();
            GlStateManager._depthMask(false);

            switch (stage) {
                case OitStage.DEPTH_BOUNDS:
                    GlStateManager._enableBlend(0);
                    GlStateManager._blendFuncSeparate(GL33C.GL_ONE, GL33C.GL_ONE, GL33C.GL_ONE, GL33C.GL_ONE);
                    GlStateManager._blendEquationSeparate(GL14C.GL_MAX, GL14C.GL_MAX);
                    break;
                case OitStage.TRANSMITTANCE:
                    GlStateManager._enableBlend(0);
                    GlStateManager._enableBlend(1);
                    GlStateManager._blendFuncSeparate(GL33C.GL_ONE, GL33C.GL_ONE, GL33C.GL_ONE, GL33C.GL_ONE);
                    GlStateManager._blendEquationSeparate(GL33C.GL_FUNC_ADD, GL33C.GL_FUNC_ADD);

                    linkRenderpearlSampler(renderPass, oitShader.getId(), "DepthBoundsSampler", 2);
                    break;

                case OitStage.ACCUMULATE:
                    GlStateManager._enableBlend(0);
                    GlStateManager._blendFuncSeparate(GL33C.GL_ONE, GL33C.GL_ONE, GL33C.GL_ONE, GL33C.GL_ONE);
                    GlStateManager._blendEquationSeparate(GL33C.GL_FUNC_ADD, GL33C.GL_FUNC_ADD);

                    TerrainTextures.bindLight();

                    linkRenderpearlSampler(renderPass, oitShader.getId(), "DepthBoundsSampler", 2);
                    linkRenderpearlSampler(renderPass, oitShader.getId(), "Coeff0", 3);
                    linkRenderpearlSampler(renderPass, oitShader.getId(), "Coeff1", 4);
                    break;
            }
        }
        //?}

        glBufferAddressRangeNV(GL_DRAW_INDIRECT_ADDRESS_NV, 0, commandAddr, regionCount*8L);
        timing.marker();
        glMultiDrawMeshTasksIndirectNV( 0, regionCount, 0);
        timing.marker();
        timing.tick();
        GL45C.glBindSampler(0, 0);
        GL45C.glBindSampler(1, 0);
    }

    public void delete() {
        super.delete();
        shader.delete();
        //? if >= 26.3 {
        for (var s : oitShaders) {
            s.delete();
        }
        //?}
    }
}
