package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
interface VulkanBufferMapping {
    fun `polydium$isPersistentlyMapped`(): Boolean {
        throw UnsupportedOperationException()
    }
}
//?}
