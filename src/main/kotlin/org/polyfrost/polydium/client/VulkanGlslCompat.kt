package org.polyfrost.polydium.client

//? if >= 1.21.11 {
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.shaderc.Shaderc

import java.nio.ByteBuffer

object VulkanGlslCompat {
    private val FRAG_DEPTH_ERROR = Regex("'(?:gl_FragDepth|depth layout qualifier)' :")
    private val FRAG_DEPTH_REDECLARATION = Regex(
        "(?:\\b(?:layout\\s*\\([^)]*\\)|invariant|precise)\\s*)*\\bout\\s+(?:(?:invariant|precise|lowp|mediump|highp)\\s+)*float\\s+gl_FragDepth\\s*;"
    )
    private val DEPTH_RANGE_MEMBER = Regex("\\bgl_DepthRange\\s*\\.\\s*(near|far|diff)\\b")

    fun interface SpvCompiler {
        fun compile(source: ByteBuffer, options: Long): Long
    }

    @JvmStatic fun compile(compiler: Long, source: ByteBuffer, type: Int, filename: ByteBuffer, entrypoint: ByteBuffer, options: Long, spv: SpvCompiler): Long =
        ReservedWordRetry.compile(options) { opts ->
            val first = spv.compile(source, opts)
            val error = Shaderc.shaderc_result_get_error_message(first).orEmpty()
            val fragDepth = FRAG_DEPTH_ERROR.containsMatchIn(error)
            if (!fragDepth && "'gl_DepthRange' :" !in error) return@compile first

            val preprocessed = Shaderc.shaderc_compile_into_preprocessed_text(compiler, source, type, filename, entrypoint, opts)
            val text = Shaderc.shaderc_result_get_bytes(preprocessed)?.let { MemoryUtil.memUTF8(it) }
            Shaderc.shaderc_result_release(preprocessed)
            if (text == null) return@compile first

            Shaderc.shaderc_result_release(first)
            val patched = MemoryUtil.memUTF8(patch(text, fragDepth), false)
            try {
                spv.compile(patched, opts)
            } finally {
                MemoryUtil.memFree(patched)
            }
        }

    @JvmStatic private fun patch(source: String, fragDepth: Boolean): String = source
        .replace(FRAG_DEPTH_REDECLARATION) { if (!fragDepth) it.value else if ("invariant" in it.value) "invariant gl_FragDepth;" else "" }
        .replace(DEPTH_RANGE_MEMBER) { if (it.groupValues[1] == "near") "0.0" else "1.0" }
}
//?}
