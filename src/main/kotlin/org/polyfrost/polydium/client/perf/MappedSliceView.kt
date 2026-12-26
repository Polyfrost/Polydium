package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer

import java.nio.ByteBuffer

class MappedSliceView : GpuBuffer.MappedView {
    // set before the view is handed out
    @JvmField var data: ByteBuffer? = null

    override fun data(): ByteBuffer = this.data.uncheckedCast()

    override fun close() {
    }
}
*///?}
