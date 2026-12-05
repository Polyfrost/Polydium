package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DirectRenderingDefaultTest {
    @Test
    fun lowBandwidth() {
        listOf(
            "Intel(R) UHD Graphics 620",
            "Mesa Intel(R) Iris(R) Xe Graphics (TGL GT2)",
            "AMD Radeon(TM) Graphics",
            "AMD Radeon 780M",
            "AMD Radeon Graphics (renoir, LLVM 15.0.7, DRM 3.49)",
            "NVIDIA GeForce GTX 1650/PCIe/SSE2",
            "NVIDIA GeForce MX450/PCIe/SSE2",
            "NVIDIA GeForce GT 1030/PCIe/SSE2",
            "AMD Radeon RX 560 Series",
        ).forEach { assertTrue(DirectRenderingDefault.isLowBandwidth(it), it) }
    }

    @Test
    fun highBandwidth() {
        listOf(
            "NVIDIA GeForce RTX 4070/PCIe/SSE2",
            "NVIDIA GeForce GTX 1060 6GB/PCIe/SSE2",
            "AMD Radeon RX 7800 XT",
            "Intel(R) Arc(TM) A770 Graphics",
            "Intel(R) Arc(TM) B580 Graphics",
            "llvmpipe (LLVM 15.0.7, 256 bits)",
            "Apple M2",
        ).forEach { assertFalse(DirectRenderingDefault.isLowBandwidth(it), it) }
        assertFalse(DirectRenderingDefault.isLowBandwidth(null))
    }
}
