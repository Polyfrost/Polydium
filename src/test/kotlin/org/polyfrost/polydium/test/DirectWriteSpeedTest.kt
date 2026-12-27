package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.VertexCopies

class DirectWriteSpeedTest {
    @Test
    fun onlySustainedSlowWritesMoveToSystemMemory() {
        val bytes = 256L * 1024
        repeat(100) {
            VertexCopies.measureDirectWrite(bytes, bytes / 10)
            VertexCopies.measureDirectWrite(bytes, bytes * 5)
        }
        assertFalse(VertexCopies.stagesUploads())
        repeat(64 * 32) { VertexCopies.measureDirectWrite(4096, 4096 * 5) }
        assertTrue(VertexCopies.stagesUploads())
    }
}
