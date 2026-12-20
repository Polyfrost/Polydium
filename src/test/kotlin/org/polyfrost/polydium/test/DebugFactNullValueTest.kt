package org.polyfrost.polydium.test

//? if >= 26.4 {
import net.minecraft.client.gui.components.debug.DebugFact
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

class DebugFactNullValueTest {
    @Suppress("UNCHECKED_CAST") // intentional unsafe cast
    private fun <T> unsafeNull(): T = null as T

    @Test
    fun missingServerBrandDoesNotThrow() {
        assertDoesNotThrow { DebugFact().text("\"").value(unsafeNull<String>()) }
    }
}
//?}
