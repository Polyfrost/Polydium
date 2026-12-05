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
    fun `blocks MDI on Intel OpenGL except Arc`() {
        assertTrue(SodiumGlIndirect.hasIntelGlMultiDrawIndirectIssues("OpenGL", "Intel", "Intel(R) UHD Graphics 620"))
        assertFalse(SodiumGlIndirect.hasIntelGlMultiDrawIndirectIssues("OpenGL", "Intel", "Intel(R) Arc(TM) A770 Graphics"))
        assertFalse(SodiumGlIndirect.hasIntelGlMultiDrawIndirectIssues("Vulkan", "Intel Corporation", "Intel(R) UHD Graphics 620"))
        assertFalse(SodiumGlIndirect.hasIntelGlMultiDrawIndirectIssues("OpenGL", "NVIDIA Corporation", "NVIDIA GeForce RTX 4070"))
    }

    @Test
    fun `allows MDI only with base instance support and no Intel GL issue`() {
        assertTrue(SodiumGlIndirect.allowsMultiDrawIndirect(true, true, "OpenGL", "NVIDIA Corporation", "NVIDIA GeForce RTX 4070"))
        assertTrue(SodiumGlIndirect.allowsMultiDrawIndirect(true, true, "Vulkan", "Intel Corporation", "Intel(R) UHD Graphics 620"))
        assertTrue(SodiumGlIndirect.allowsMultiDrawIndirect(true, true, "OpenGL", "Intel", "Mesa Intel(R) Arc(tm) Graphics (MTL)"))
        assertFalse(SodiumGlIndirect.allowsMultiDrawIndirect(true, true, "OpenGL", "Intel", "Mesa Intel(R) UHD Graphics 620 (KBL GT2)"))
        assertFalse(SodiumGlIndirect.allowsMultiDrawIndirect(false, true, "OpenGL", "ATI Technologies Inc.", "AMD Radeon RX 6600"))
        assertFalse(SodiumGlIndirect.allowsMultiDrawIndirect(true, false, "OpenGL", "ATI Technologies Inc.", "AMD Radeon RX 6600"))
    }
}
//?}
