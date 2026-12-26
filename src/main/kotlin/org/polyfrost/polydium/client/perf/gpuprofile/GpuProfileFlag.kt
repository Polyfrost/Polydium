package org.polyfrost.polydium.client.perf.gpuprofile

object GpuProfileFlag {
    @JvmField val ENABLED: Boolean = java.lang.Boolean.getBoolean("polydium.gpuProfiler")
}
