package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.backend.opengl.GlBuffer

import java.nio.ByteBuffer

object GlSubData {
    @JvmStatic fun applies(buffer: GpuBuffer): Boolean = buffer is GlBuffer.Direct && !buffer.isClosed && !buffer.canPersistentMap

    @JvmStatic fun write(buffer: GpuBuffer, offset: Long, src: ByteBuffer) {
        val gl = buffer.uncheckedCast<GlBuffer.Direct>()
        gl.dsa.bufferSubData(gl.handle(), offset, src, gl.usage())
    }
}
//?}
