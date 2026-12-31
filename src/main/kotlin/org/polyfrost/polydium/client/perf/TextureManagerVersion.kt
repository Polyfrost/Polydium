package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
interface TextureManagerVersion {
    fun `polydium$getVersion`(): Int {
        throw UnsupportedOperationException()
    }
}
//?}
