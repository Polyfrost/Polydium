package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import org.lwjgl.system.MemoryStack

object RenderThreadStack {
    private var thread: Thread? = null
    private var stack: MemoryStack? = null

    @JvmStatic fun capture(captured: MemoryStack) {
        if (thread == null) {
            stack = captured
            thread = Thread.currentThread()
        }
    }

    @JvmStatic fun isOwner(): Boolean = Thread.currentThread() === thread

    @JvmStatic fun stack(): MemoryStack? = stack
}
//?}
