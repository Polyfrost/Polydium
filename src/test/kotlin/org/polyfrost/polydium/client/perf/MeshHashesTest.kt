package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer

class MeshHashesTest {
    private val segments = intArrayOf(4, 0, 8, 1)

    @Test
    fun `any changed byte, length or segment changes the hash`() {
        val bytes = ByteArray(83) { it.toByte() }
        val hash = MeshHashes.of(ByteBuffer.wrap(bytes), segments)

        assertEquals(hash, MeshHashes.of(ByteBuffer.wrap(bytes.clone()), segments.clone()))
        for (index in bytes.indices) {
            val changed = bytes.clone().also { it[index] = (it[index] + 1).toByte() }
            assertNotEquals(hash, MeshHashes.of(ByteBuffer.wrap(changed), segments))
        }
        assertNotEquals(hash, MeshHashes.of(ByteBuffer.wrap(bytes.copyOf(84)), segments))
        assertNotEquals(hash, MeshHashes.of(ByteBuffer.wrap(bytes), intArrayOf(8, 0, 4, 1)))
    }

    @Test
    fun `only a known identical mesh matches`() {
        assertTrue(MeshHashes.matches(42L, 42L))
        assertTrue(MeshHashes.matches(MeshHashes.EMPTY, MeshHashes.EMPTY))
        assertFalse(MeshHashes.matches(MeshHashes.UNKNOWN, MeshHashes.UNKNOWN))
        assertFalse(MeshHashes.matches(MeshHashes.UNKNOWN, MeshHashes.EMPTY))
        assertFalse(MeshHashes.matches(MeshHashes.EMPTY, 42L))
    }
}
