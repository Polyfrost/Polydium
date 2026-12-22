package org.polyfrost.polydium.test

//? if >= 1.21.10 {
import org.joml.Matrix4f
import org.joml.Vector3f
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.perf.WorldTextBlocks

class WorldTextBlocksTest {
    private fun check(stride: Int, lightOffset: Int) {
        val ints = stride / 4
        val vertices = 8
        val block = IntArray(vertices * ints) { i ->
            if (i % ints < 3) (i * 0.75f - 9f).toRawBits() else i * 7919
        }
        val pose = Matrix4f().translate(3f, -2f, 5f).rotateXYZ(0.3f, 1.1f, -0.7f).scale(0.025f, -0.025f, 0.025f)
        val light = 0x00F000A0
        val out = MemoryUtil.memAlloc(vertices * stride + 4)
        try {
            out.putInt(vertices * stride, 0x5A5A5A5A)
            WorldTextBlocks.write(block, stride, lightOffset, pose, light, MemoryUtil.memAddress(out))
            for (vertex in 0 until vertices) {
                val at = vertex * ints
                val expected = pose.transformPosition(Vector3f(Float.fromBits(block[at]), Float.fromBits(block[at + 1]), Float.fromBits(block[at + 2])))
                assertEquals(expected.x, out.getFloat(vertex * stride), 1e-4f)
                assertEquals(expected.y, out.getFloat(vertex * stride + 4), 1e-4f)
                assertEquals(expected.z, out.getFloat(vertex * stride + 8), 1e-4f)
                for (i in 3 until ints) {
                    assertEquals(if (i * 4 == lightOffset) light else block[at + i], out.getInt(vertex * stride + i * 4))
                }
            }
            assertEquals(0x5A5A5A5A, out.getInt(vertices * stride))
        } finally {
            MemoryUtil.memFree(out)
        }
    }

    @Test
    fun `lit vertices are transformed and take the new light`() {
        check(28, 20)
        check(28, 24)
    }

    @Test
    fun `unlit vertices keep every other attribute`() = check(24, -1)
}
//?}
