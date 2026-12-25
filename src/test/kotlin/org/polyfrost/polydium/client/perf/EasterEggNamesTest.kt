package org.polyfrost.polydium.client.perf

//? if < 1.21.10 {
/*import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EasterEggNamesTest {
    private fun parts(vararg parts: String): Component {
        val root = Component.literal(parts[0])
        for (i in 1 until parts.size) root.append(Component.literal(parts[i]).withStyle(ChatFormatting.RED))
        return root
    }

    @Test
    fun `finds the same names as reading the whole name`() {
        val names = listOf(
            parts("Dinnerbone"), parts("Grumm"), parts("Toast"), parts("Dinner", "bone"), parts("", "Grumm", ""),
            parts("§cDinnerbone"), parts("§c§lDinnerbone§r"), parts("Dinnerbone§r"), parts("Dinnerbon§re"), parts("§", "cToast"), parts("Toa", "§", "lst"),
            parts("Dinnerbone2"), parts("Dinnerbon"), parts("Dinnerbone 2§r"), parts("Toasted"), parts("Toast§z"), parts("§"), parts(""),
        )
        for (name in names) {
            val stripped = ChatFormatting.stripFormatting(name.string)
            for (target in listOf("Dinnerbone", "Grumm", "Toast")) {
                val read = EasterEggNames.bounded(name, maxOf(target.length, if (target == "Grumm") "Dinnerbone".length else 0)) ?: name.string
                assertEquals(target == stripped, target == ChatFormatting.stripFormatting(read), "'${name.string}' vs $target")
            }
        }
    }
}
*///?}
