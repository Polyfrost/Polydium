package org.polyfrost.polydium.client.perf

object LightNibbleView {
    @Volatile @JvmField var viewer: Thread? = null
}
