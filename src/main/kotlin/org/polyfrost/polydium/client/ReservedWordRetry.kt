package org.polyfrost.polydium.client

//? if >= 1.21.11 {
import org.lwjgl.util.shaderc.Shaderc

import java.util.function.LongUnaryOperator
import java.util.regex.Matcher
import java.util.regex.Pattern

object ReservedWordRetry {
    private val RESERVED = Pattern.compile("'(\\w+)' : Reserved word")

    @JvmStatic fun compile(options: Long, compiler: LongUnaryOperator): Long {
        val first = compiler.applyAsLong(options)
        if (succeeded(first) || !reserved(first).find()) return first

        val retryOptions = Shaderc.shaderc_compile_options_clone(options)
        try {
            val renamed = HashSet<String>()
            var result = first
            while (true) {
                var retry = false
                val m = reserved(result)
                while (m.find()) {
                    if (renamed.add(m.group(1))) {
                        Shaderc.shaderc_compile_options_add_macro_definition(retryOptions, m.group(1), "polydium_${m.group(1)}")
                        retry = true
                    }
                }
                if (result != first) Shaderc.shaderc_result_release(result)
                if (!retry) return first

                result = compiler.applyAsLong(retryOptions)
                if (succeeded(result)) {
                    Shaderc.shaderc_result_release(first)
                    return result
                }
            }
        } finally {
            Shaderc.shaderc_compile_options_release(retryOptions)
        }
    }

    @JvmStatic private fun succeeded(result: Long): Boolean = Shaderc.shaderc_result_get_compilation_status(result) == Shaderc.shaderc_compilation_status_success

    @JvmStatic private fun reserved(result: Long): Matcher = RESERVED.matcher(Shaderc.shaderc_result_get_error_message(result).toString())
}
//?}
