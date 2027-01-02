package org.polyfrost.polydium.test

//? if >= 1.21.8 && < 26.3 {
/*import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.polyfrost.polydium.client.fix.IntelGen7

class IntelGen7Test {
    @ParameterizedTest
    @CsvSource(
        "Intel, Intel(R) HD Graphics 2500, 3.3.0 - Build 10.18.10.5161, true",
        "Intel, Intel(R) HD Graphics 4000, 3.3.0 - Build 10.18.10.4358, true",
        "Intel, Intel(R) HD Graphics (BYT), 3.3.0 - Build 10.18.10.4358, true",
        "Intel, Intel(R) HD Graphics, 3.3.0 - Build 10.18.10.5161, true",
        "Intel, Intel(R) HD Graphics, 3.3.0 - Build 20.19.15.5063, false",
        "Intel, Intel(R) UHD Graphics, 3.3.0 - Build 31.0.101.2111, false",
        "Intel, Intel(R) UHD Graphics 630, 3.3.0 - Build 31.0.101.2111, false",
        "Intel, Intel(R) Iris(R) Xe Graphics, 3.3.0 - Build 31.0.101.5186, false",
        "Intel, Intel(R) Arc(TM) A770 Graphics, 3.3.0 - Build 32.0.101.6078, false",
        "Intel, Mesa Intel(R) HD Graphics 4000 (IVB GT2), 4.2 (Core Profile) Mesa 24.0.5, false",
        "NVIDIA Corporation, NVIDIA RTX 4000 Ada Generation/PCIe/SSE2, 3.3.0 NVIDIA 560.94, false",
    )
    fun `matches only Gen7 on Windows`(vendor: String, renderer: String, version: String, expected: Boolean) =
        assertEquals(expected, IntelGen7.matches(vendor, renderer, version))
}
*///?}
