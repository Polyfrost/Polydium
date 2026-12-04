/*
 * Sampler setup copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 1.21.10,
 * src/main/java/me/cortex/nvidium/renderers/PrimaryTerrainRasterizer.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl;

//? if < 1.21.11 {
/*import static org.lwjgl.opengl.GL45C.*;

/^* Stand-in for the vanilla GpuSampler, which only exists from 1.21.11 on. ^/
public final class GpuSampler {
    public static final GpuSampler BLOCK = new GpuSampler(GL_NEAREST_MIPMAP_LINEAR, GL_NEAREST, GL_REPEAT);
    public static final GpuSampler LIGHT = new GpuSampler(GL_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE);

    private final int id;

    private GpuSampler(int minFilter, int magFilter, int wrap) {
        id = glGenSamplers();
        glSamplerParameteri(id, GL_TEXTURE_MIN_FILTER, minFilter);
        glSamplerParameteri(id, GL_TEXTURE_MAG_FILTER, magFilter);
        glSamplerParameteri(id, GL_TEXTURE_WRAP_S, wrap);
        glSamplerParameteri(id, GL_TEXTURE_WRAP_T, wrap);
        if (minFilter == GL_NEAREST_MIPMAP_LINEAR) {
            glSamplerParameterf(id, GL_TEXTURE_MIN_LOD, 0);
            glSamplerParameterf(id, GL_TEXTURE_MAX_LOD, 4);
        }
    }

    public int getId() {
        return id;
    }
}
*///?}
