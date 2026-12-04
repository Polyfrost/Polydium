/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/gl/RenderDevice.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl;

import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.buffers.*;
import org.polyfrost.polydium.mesh.gl.buffers.*;

//? if >= 1.21.11 {
import net.minecraft.util.Util;
//?} else
/*import net.minecraft.Util;*/
import org.lwjgl.opengl.GL;

import static org.lwjgl.opengl.ARBDirectStateAccess.glCopyNamedBufferSubData;
import static org.lwjgl.opengl.ARBDirectStateAccess.glFlushMappedNamedBufferRange;
import static org.lwjgl.opengl.GL11C.GL_RENDERER;
import static org.lwjgl.opengl.GL11C.glGetString;
import static org.lwjgl.opengl.GL15C.glIsBuffer;
import static org.lwjgl.opengl.GL42C.glMemoryBarrier;

public class RenderDevice implements MeshDevice {
    public static void checkSystemIsCapable() {
        var cap = GL.getCapabilities();
        boolean supported = cap.GL_NV_mesh_shader &&
                cap.GL_NV_uniform_buffer_unified_memory &&
                cap.GL_NV_vertex_buffer_unified_memory &&
                cap.GL_NV_representative_fragment_test &&
                cap.GL_ARB_sparse_buffer &&
                cap.GL_NV_bindless_multi_draw_indirect &&
                cap.GL_NV_gpu_shader5 &&
                cap.GL_NV_bindless_texture &&
                cap.GL_NV_shader_buffer_load &&
                cap.GL_KHR_shader_subgroup;
        Nvidium.GL_BARYCENTRIC = cap.GL_NV_fragment_shader_barycentric;
        Nvidium.MESH_UNSUPPORTED_REASON = supported ? Nvidium.gpuTierReason(true, false, false, String.valueOf(glGetString(GL_RENDERER))) : "missing NVIDIA GL extensions";
        supported = Nvidium.MESH_UNSUPPORTED_REASON == null;
        Nvidium.GL_COMPATIBLE = supported;
        if (supported) {
            Nvidium.LOGGER.info("All capabilities met");
        } else {
            Nvidium.LOGGER.info("GL_NV_mesh_shader terrain unavailable: {}", Nvidium.MESH_UNSUPPORTED_REASON);
        }
        if (supported && Util.getPlatform() == Util.OS.LINUX) {
            Nvidium.LOGGER.warn("Linux currently uses fallback terrain buffer due to driver inconsistencies, expect increase vram usage");
            Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER = false;
        }
    }

    public PersistentClientMappedBuffer createClientMappedBuffer(long size) {
        return new PersistentClientMappedBuffer(size);
    }

    public void flush(IClientMappedBuffer buffer, long offset, int size) {
        int id = ((GlObject)buffer).getId();
        glFlushMappedNamedBufferRange(id, offset, size);
    }

    public void barrier(int flags) {
        glMemoryBarrier(flags);
    }

    public void copyBuffer(Buffer src, Buffer dst, long srcOffset, long dstOffset, long size) {
        glCopyNamedBufferSubData(((GlObject)src).getId(), ((GlObject)dst).getId(), srcOffset, dstOffset, size);
    }

    public PersistentSparseAddressableBuffer createSparseBuffer(long totalSize) {
        return new PersistentSparseAddressableBuffer(totalSize);
    }

    public IDeviceMappedBuffer createDeviceOnlyMappedBuffer(long size) {
        return new DeviceOnlyMappedBuffer(size);
    }
}
