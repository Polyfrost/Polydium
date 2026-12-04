/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/renderers/SortRegionSectionPhase.java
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
import static org.lwjgl.opengl.GL43C.glDispatchCompute;

public class SortRegionSectionPhase extends Phase {
    private final Shader shader = Shader.make()
            .addSource(COMPUTE, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/sorting/region_section_sorter.comp")))
            .compile();

    public SortRegionSectionPhase() {
    }

    public void dispatch(int sortingRegionCount) {
        shader.bind();
        timing.marker();
        glDispatchCompute(sortingRegionCount, 1, 1);
        timing.marker();
        timing.tick();
    }

    public void delete() {
        super.delete();
        shader.delete();
    }
}
