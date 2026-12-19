package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.backend.opengl.GlBuffer;

import java.nio.ByteBuffer;

public final class GlSubData {
    private GlSubData() {
    }

    public static boolean applies(GpuBuffer buffer) {
        return buffer instanceof GlBuffer.Direct direct && !direct.isClosed() && !direct.canPersistentMap;
    }

    public static void write(GpuBuffer buffer, long offset, ByteBuffer src) {
        GlBuffer.Direct gl = (GlBuffer.Direct) buffer;
        gl.dsa.bufferSubData(gl.handle(), offset, src, gl.usage());
    }
}
//?}
