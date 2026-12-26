package org.polyfrost.polydium.test

//? if < 1.21.11 {
/*import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import org.junit.jupiter.api.Assertions.assertEquals
*///?}
import org.junit.jupiter.api.Assertions.assertFalse
//? if < 1.21.11
/*import org.junit.jupiter.api.Assertions.assertNotEquals*/
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.DirectVertexBuffers

class DirectVertexScanTest {
    @Test
    fun `added members do not disable direct writes`() {
        assertTrue(DirectVertexBuffers.addsOnly("etf\$getProvider"))
        assertTrue(DirectVertexBuffers.addsOnly("lambda\$etf\$initETFVertexConsumer\$0"))
    }

    @Test
    fun `reviewed third party mixins do not disable direct writes`() {
        val handler = String::class.java.getMethod("length")
        assertTrue(DirectVertexBuffers.harmless("xaeroplus.mixin.client.mc.MixinBufferBuilder", handler))
        assertTrue(DirectVertexBuffers.harmless("fi.dy.masa.litematica.mixin.render.MixinBufferBuilder", handler))
        assertTrue(DirectVertexBuffers.harmless("org.polyfrost.compose.minecraft.mixin.host.Mixin_HudDrawCounter", handler))
        assertTrue(DirectVertexBuffers.harmless("net.irisshaders.batchedentityrendering.mixin.MixinBufferBuilder_SegmentRendering", handler))
        assertTrue(DirectVertexBuffers.harmless("me.fzzyhmstrs.particle_core.mixins.BufferBuilderVertexMixin", handler))
    }

    @Test
    fun `handlers and possible overwrites do`() {
        assertFalse(DirectVertexBuffers.addsOnly("handler\$cag000\$entityculling\$tryExtractRenderState"))
        assertFalse(DirectVertexBuffers.addsOnly("wrapOperation\$gme000\$polyplus\$writeGlyphIntoTarget"))
        assertFalse(DirectVertexBuffers.addsOnly("addVertex"))
    }

    //? if < 1.21.11 {
    /*@Test
    fun `only quads are written directly, since Iris splits triangle strips in endLastVertex`() {
        val state = DirectVertexBuffers::class.java.getDeclaredField("state").apply { isAccessible = true }
        val previous = state.getInt(null)
        state.setInt(null, 1)
        try {
            assertNotEquals(0L, reserve(VertexFormat.Mode.QUADS))
            assertEquals(0L, reserve(VertexFormat.Mode.TRIANGLE_STRIP))
        } finally {
            state.setInt(null, previous)
        }
    }

    private fun reserve(mode: VertexFormat.Mode): Long = ByteBufferBuilder(1024).use {
        val format = DefaultVertexFormat.NEW_ENTITY
        DirectVertexBuffers.reserve(BufferBuilder(it, mode, format), format, format.vertexSize, 4)
    }
    *///?}
}
