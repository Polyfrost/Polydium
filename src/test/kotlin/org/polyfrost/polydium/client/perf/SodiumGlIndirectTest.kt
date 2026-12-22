package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.renderpearl.api.device.DeviceType
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SodiumGlIndirectTest {
    @Test
    fun `never copies commands on Intel Mesa`() {
        assertFalse(SodiumGlIndirect.copiesToDevice(DeviceType.INTEGRATED, "Mesa Intel(R) Iris(R) Xe Graphics (TGL GT2)"))
        assertFalse(SodiumGlIndirect.copiesToDevice(DeviceType.DISCRETE, "Mesa Intel(R) Arc(tm) Graphics (MTL)"))
    }

    @Test
    fun `copies commands on discrete and unknown GPUs only`() {
        assertTrue(SodiumGlIndirect.copiesToDevice(DeviceType.OTHER, "AMD Radeon RX 6600"))
        assertTrue(SodiumGlIndirect.copiesToDevice(DeviceType.DISCRETE, "Intel(R) Arc(TM) A770 Graphics"))
        assertFalse(SodiumGlIndirect.copiesToDevice(DeviceType.INTEGRATED, "Intel(R) HD Graphics 4000"))
        assertFalse(SodiumGlIndirect.copiesToDevice(DeviceType.CPU, "llvmpipe"))
    }

    @Test
    fun `blocks MDI on every Intel GPU`() {
        assertTrue(SodiumGlIndirect.isIntel("INTEL"))
        assertTrue(SodiumGlIndirect.isIntel("Intel"))
        assertTrue(SodiumGlIndirect.isIntel("Intel Corporation"))
        assertFalse(SodiumGlIndirect.isIntel("AMD"))
        assertFalse(SodiumGlIndirect.isIntel("NVIDIA Corporation"))
    }

    @Test
    fun `allows MDI only with base instance support on non-Intel GPUs`() {
        assertTrue(SodiumGlIndirect.allowsMultiDrawIndirect(true, true, "NVIDIA Corporation"))
        assertFalse(SodiumGlIndirect.allowsMultiDrawIndirect(true, true, "Intel Corporation"))
        assertFalse(SodiumGlIndirect.allowsMultiDrawIndirect(false, true, "ATI Technologies Inc."))
        assertFalse(SodiumGlIndirect.allowsMultiDrawIndirect(true, false, "ATI Technologies Inc."))
    }
}
//?} else if >= 1.21.8 {
/*import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SodiumGlIndirectTest {
    @Test
    fun `mapped ring grows to the next power of two and stops at its limit`() {
        val size = 1 shl 20
        assertEquals(size, SodiumGlIndirect.grownSize(size, 0))
        assertEquals(size, SodiumGlIndirect.grownSize(size, size.toLong()))
        assertEquals(size * 2, SodiumGlIndirect.grownSize(size, size + 1L))
        assertEquals(size * 4, SodiumGlIndirect.grownSize(size, size * 4L))
        assertEquals(16 shl 20, SodiumGlIndirect.grownSize(size, 1L shl 40))
        assertEquals(16 shl 20, SodiumGlIndirect.grownSize(16 shl 20, 1L shl 40))
    }
}
*///?}
