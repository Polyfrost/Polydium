package org.polyfrost.polydium.test

//? if >= 26.4 {
import net.minecraft.client.gui.components.debug.DebugFact
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DebugFactNullValueTest {
    @Test
    fun missingServerBrandDoesNotThrow() {
        assertEquals("\"unknown\"", DebugFact().text("\"").value(System.getProperty("polydium.test.unset")).text("\"").result().string)
    }

    @Test
    fun presentValueIsKept() {
        assertEquals("vanilla", DebugFact().value("vanilla").result().string)
    }
}
//?}
