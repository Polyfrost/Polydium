package org.polyfrost.polydium.compat

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TooltipWheelTest {
    private var offset = 0

    private fun move() {
        if (!TooltipWheel.hold { offset += 10 }) offset += 10
    }

    @AfterEach fun reset() = TooltipWheel.end()

    @Test fun `scroll used by the screen leaves the tooltip alone`() {
        TooltipWheel.begin()
        move()
        TooltipWheel.screenAnswered(true)
        TooltipWheel.end()
        assertEquals(0, offset)
    }

    @Test fun `unused scroll moves the tooltip once`() {
        TooltipWheel.begin()
        move()
        assertEquals(0, offset)
        TooltipWheel.screenAnswered(false)
        TooltipWheel.end()
        assertEquals(10, offset)
    }

    @Test fun `moves outside the wait run directly`() {
        move()
        TooltipWheel.begin()
        TooltipWheel.screenAnswered(false)
        move()
        TooltipWheel.end()
        assertEquals(20, offset)
    }

    @Test fun `a scroll no screen saw is dropped`() {
        TooltipWheel.begin()
        move()
        TooltipWheel.end()
        TooltipWheel.begin()
        TooltipWheel.screenAnswered(false)
        assertEquals(0, offset)
    }
}
