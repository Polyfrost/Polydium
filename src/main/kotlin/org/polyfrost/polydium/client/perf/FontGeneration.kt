package org.polyfrost.polydium.client.perf

import org.polyfrost.polydium.api.PolydiumText

object FontGeneration {
    @JvmStatic fun get(): Int = PolydiumText.generation()

    @JvmStatic fun bump() {
        PolydiumText.advance()
    }
}
