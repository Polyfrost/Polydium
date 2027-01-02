package org.polyfrost.polydium.client.perf

//? if >= 26.4 {
interface DebugGroupSwitch {
    fun `polydium$disableDebugGroups`() {
        throw UnsupportedOperationException()
    }
}
//?}
