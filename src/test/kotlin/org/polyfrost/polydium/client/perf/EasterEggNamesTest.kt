package org.polyfrost.polydium.client.perf

//? if < 26.4 {
/*import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class EasterEggNamesTest {
    @Test
    fun `reads names that are one piece of text and leaves the rest to vanilla`() {
        for (name in listOf(Component.empty(), Component.literal("Grumm"), Component.literal("§cDinnerbone").withStyle(ChatFormatting.RED))) {
            assertEquals(name.string, EasterEggNames.literal(name))
        }
        assertNull(EasterEggNames.literal(Component.literal("Dinner").append("bone")))
        assertNull(EasterEggNames.literal(Component.translatable("Toast")))
    }

    //? if >= 1.21.10 {
    @Test
    fun `matches the same names as reading all of the name`() {
        for (parts in listOf(listOf("Dinner", "bone"), listOf("", "Dinnerbone", ""), listOf("Dinnerbone", "2"), listOf("Dinner", "bone2"), listOf("Dinnerbon"), listOf("Dinner", "bone", "2", "3"))) {
            val name = parts.fold(Component.empty()) { name, part -> name.append(part) }
            assertEquals("Dinnerbone" == name.string, "Dinnerbone" == EasterEggNames.start(name, "Dinnerbone".length), name.string)
        }
        assertEquals("RainbowSheepX", EasterEggNames.start(Component.literal("RainbowSheep").append("X"), "RainbowSheep".length))
    }
    //?}
}
*///?}
