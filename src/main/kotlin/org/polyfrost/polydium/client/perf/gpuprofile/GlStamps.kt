package org.polyfrost.polydium.client.perf.gpuprofile

//? if < 26.2 {
/*
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL15C
import org.lwjgl.opengl.GL33C
import org.lwjgl.opengl.GLCapabilities

internal class GlStamps internal constructor(size: Int) : GpuStamps {
    private val queries: IntArray

    init {
        val caps = GL.getCapabilities()

        if (!caps.OpenGL33 && !caps.GL_ARB_timer_query)
            throw UnsupportedOperationException("this OpenGL context has no timestamp queries (needs OpenGL 3.3 or ARB_timer_query)")

        queries = IntArray(size)
        GL15C.glGenQueries(queries)
    }

    override fun write(query: Int, context: Any?) {
        GL33C.glQueryCounter(queries[query], GL33C.GL_TIMESTAMP)
    }

    override fun read(first: Int, count: Int, nanos: LongArray): Boolean {
        if (GL15C.glGetQueryObjecti(queries[first + count - 1], GL15C.GL_QUERY_RESULT_AVAILABLE) == 0)
            return false

        for (i in 0 until count)
            nanos[i] = GL33C.glGetQueryObjecti64(queries[first + i], GL15C.GL_QUERY_RESULT)

        return true
    }

    override fun close() {
        GL15C.glDeleteQueries(queries)
    }
}
*///?}
