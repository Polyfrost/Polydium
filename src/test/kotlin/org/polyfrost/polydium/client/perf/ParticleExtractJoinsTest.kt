package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.ParticleExtractJoins.Join

class ParticleExtractJoinsTest {
    @Test
    fun `any one join never seen keeps overlap off, however often the others run`() {
        for (missing in Join.entries) {
            val joins = ParticleExtractJoins()
            repeat(3) { for (join in Join.entries) if (join != missing) joins.seen(join) }
            assertFalse(joins.hasSeen(missing))
            assertFalse(joins.allSeen(), "overlap allowed without $missing")
            joins.seen(missing)
            assertTrue(joins.allSeen())
        }
    }

    @Test
    fun `nothing is seen at first, and each join counts only for itself`() {
        assertFalse(ParticleExtractJoins().allSeen())
        for (join in Join.entries) {
            val joins = ParticleExtractJoins().apply { seen(join) }
            assertEquals(listOf(join), Join.entries.filter(joins::hasSeen))
        }
    }
}
