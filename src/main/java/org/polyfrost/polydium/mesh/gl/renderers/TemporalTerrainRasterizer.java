/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/renderers/TemporalTerrainRasterizer.java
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

public class TemporalTerrainRasterizer extends Phase {
    private final Shader shader = Shader.make()
            .addSource(TASK, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/temporal_task.glsl")))
            .addSource(MESH, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/mesh.glsl")))
            .addSource(FRAGMENT, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/terrain/frag.frag"),
                    ShaderDefines.builder().define("ALPHA_CUTOUT", 0.5f)
            )).compile();

    public TemporalTerrainRasterizer() {
    }

    public void raster(TerrainRenderPass pass, int regionCount, long commandAddr, GpuSampler terrainSampler) {
        shader.bind();

        TerrainTextures.bindBlock(pass, terrainSampler);
        TerrainTextures.bindLight();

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
    }
}
