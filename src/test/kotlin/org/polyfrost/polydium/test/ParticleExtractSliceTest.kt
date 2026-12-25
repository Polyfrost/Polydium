package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.ParticleParallelExtract

class ParticleExtractSliceTest {
    @Test
    fun slicesCoverEveryParticleOnceInOrder() {
        val items = arrayOfNulls<Any>(16)
        val particles = List(11) { "p$it" }
        particles.forEachIndexed { i, p -> items[i] = p }
        val chunks = 4
        val perChunk = (particles.size + chunks - 1) / chunks
        val seen = mutableListOf<Any?>()
        for (t in 0 until chunks) {
            val from = minOf(particles.size, t * perChunk)
            val slice = ParticleParallelExtract.Slice<Any>().apply { set(items, from, minOf(particles.size, from + perChunk)) }
            assertEquals(minOf(particles.size, from + perChunk) - from, slice.size)
            for (p in slice) seen += p
        }
        assertEquals(particles, seen)
    }

    @Test
    fun clearEmptiesTheSlice() {
        val slice = ParticleParallelExtract.Slice<Any>().apply { set(arrayOf("a", "b", "c"), 1, 3) }
        assertEquals("b", slice.peek())
        slice.clear()
        assertTrue(slice.isEmpty())
        assertNull(slice.peek())
        assertTrue(!slice.iterator().hasNext())
    }
}
//?}
