/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/renderers/CmdBufferBuilder.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
//~ identifier
package org.polyfrost.polydium.mesh.gl.renderers;

import org.polyfrost.polydium.mesh.gl.shader.Shader;
import org.polyfrost.polydium.mesh.sodiumCompat.ShaderLoader;
import net.minecraft.resources.Identifier;

import static org.polyfrost.polydium.mesh.gl.shader.ShaderType.COMPUTE;
import static org.lwjgl.opengl.GL43C.glDispatchCompute;

public class CmdBufferBuilder extends Phase {
    private final Shader shader = Shader.make()
            .addSource(COMPUTE, ShaderLoader.parse(Identifier.fromNamespaceAndPath("polydium", "mesh/occlusion/command_buffer/command_buffer_builder.comp")))
            .compile();

    public CmdBufferBuilder() {
    }

    public void dispatch(int regionCount) {
        shader.bind();
        timing.marker();
        glDispatchCompute(regionCount, 1, 1);
        timing.marker();
        timing.tick();
    }

    @Override
    public void delete() {
        super.delete();
        shader.delete();
    }
}