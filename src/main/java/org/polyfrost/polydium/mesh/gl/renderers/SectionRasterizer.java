/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/renderers/SectionRasterizer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
//~ identifier
package org.polyfrost.polydium.mesh.gl.renderers;

import org.polyfrost.polydium.mesh.gl.shader.Shader;
import org.polyfrost.polydium.mesh.sodiumCompat.ShaderLoader;
import net.minecraft.resources.Identifier;

import static org.polyfrost.polydium.mesh.gl.shader.ShaderType.*;
import static org.lwjgl.opengl.NVMeshShader.glDrawMeshTasksNV;

public class SectionRasterizer extends Phase {

    private final Shader shader = Shader.make()
            .addSource(TASK, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/occlusion/section_raster/task.glsl")))
            .addSource(MESH, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/occlusion/section_raster/mesh.glsl")))
            .addSource(FRAGMENT, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/occlusion/section_raster/fragment.glsl"))).compile();

    public void raster(int regionCount) {
        shader.bind();
        timing.marker();
        glDrawMeshTasksNV(0,regionCount);
        timing.marker();
        timing.tick();
    }

    public void delete() {
        super.delete();
        shader.delete();
    }
}
