package org.polyfrost.polydium.api

import org.polyfrost.polydium.client.perf.FontGeneration

object PolydiumText {
    //update when cache is invalidated
    @JvmStatic fun generation(): Int = FontGeneration.get()
}
