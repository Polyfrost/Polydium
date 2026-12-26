package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
interface ShaderIncludesDigest {
    fun `polydium$includesDigest`(): ByteArray? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setIncludesDigest`(digest: ByteArray) {
        throw UnsupportedOperationException()
    }
}
//?}
