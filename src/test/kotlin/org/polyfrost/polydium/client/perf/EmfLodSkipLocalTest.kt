package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EmfLodSkipLocalTest {
    @Test
    fun `remove clears the value`() {
        val local = EmfLodSkipLocal()
        local.remove()
        assertNull(local.get())
        local.set(true)
        assertEquals(true, local.get())
        local.remove()
        assertNull(local.get())
    }
}
