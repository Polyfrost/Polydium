package org.polyfrost.polydium.test

import org.joml.Vector3f
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.VectorInterner

class VectorInternerTest {
    @Test
    fun `equal vectors share one instance`() {
        val interner = VectorInterner()
        val first = Vector3f(0.25f, 0.5f, 0.46875f)
        assertSame(first, interner.intern(first))
        assertSame(first, interner.intern(Vector3f(0.25f, 0.5f, 0.46875f)))
        assertNotSame(first, interner.intern(Vector3f(0.25f, 0.5f, 0.53125f)))
    }

    @Test
    fun `equality is bitwise like Vector3f equals`() {
        val interner = VectorInterner()
        val zero = interner.intern(Vector3f(0f, 0f, 0f))
        val negZero = interner.intern(Vector3f(-0f, 0f, 0f))
        assertNotSame(zero, negZero)
        assertEquals(Vector3f(0f, 0f, 0f) == Vector3f(-0f, 0f, 0f), zero === negZero)
        val nan = interner.intern(Vector3f(Float.NaN, 1f, 1f))
        assertSame(nan, interner.intern(Vector3f(Float.NaN, 1f, 1f)))
    }

    @Test
    fun `item grid positions intern to one instance each`() {
        val interner = VectorInterner()
        val seen = HashMap<Vector3f, Any>()
        for (size in intArrayOf(16, 48, 100, 512)) {
            val scale = 1f / size
            for (i in 0..size) for (j in 0..size) for (z in floatArrayOf(0.46875f, 0.53125f)) {
                val v = Vector3f(i * scale, 1f - j * scale, z)
                val interned = interner.intern(v)
                val previous = seen.putIfAbsent(Vector3f(v), interned)
                if (previous != null) assertSame(previous, interned)
            }
        }
    }
}
