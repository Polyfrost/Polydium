package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
interface PipelineUniforms {
    fun `polydium$uniformNames`(): Array<String> {
        throw UnsupportedOperationException()
    }

    fun `polydium$uniformSlots`(): IntArray {
        throw UnsupportedOperationException()
    }

    fun `polydium$validatedPass`(): Long {
        throw UnsupportedOperationException()
    }

    fun `polydium$validatedPass`(pass: Long) {
        throw UnsupportedOperationException()
    }
}
//?}
