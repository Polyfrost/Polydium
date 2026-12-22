package org.polyfrost.polydium.client.perf

import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NotEnoughAnimationsPetHitTest {
    private val from = Vec3(0.0, 1.0, 0.0)
    private val to = Vec3(1.0, 1.0, 0.0)
    private val box = AABB(0.0, 0.0, 0.0, 1.0, 2.0, 1.0)

    @Test
    fun `answers only the same ray in the same tick`() {
        val miss = NotEnoughAnimationsPetHit.of(5, from, to, box, null)
        assertTrue(miss.answers(5, Vec3(0.0, 1.0, 0.0), Vec3(1.0, 1.0, 0.0), AABB(0.0, 0.0, 0.0, 1.0, 2.0, 1.0)))
        assertFalse(miss.answers(6, from, to, box))
        assertFalse(miss.answers(5, to, to, box))
        assertFalse(miss.answers(5, from, from, box))
        assertFalse(miss.answers(5, from, to, box.inflate(0.1)))
    }
}
