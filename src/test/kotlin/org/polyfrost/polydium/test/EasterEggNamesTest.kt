package org.polyfrost.polydium.test

//? if < 26.4 {
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.EasterEggNames

class EasterEggNamesTest {
    private val targets = listOf("Dinnerbone", "Grumm", "Toast", "jeb_")

    private fun parts(vararg parts: String): Component {
        val root = Component.literal(parts[0])
        for (i in 1 until parts.size) root.append(Component.literal(parts[i]).withStyle(ChatFormatting.RED))
        return root
    }

    private fun checkStripped(text: Component) {
        val plain = ChatFormatting.stripFormatting(text.string)
        for (target in targets) {
            assertEquals(target == plain, EasterEggNames.strippedEquals(text, target), "'${text.string}' vs $target")
        }
    }

    private fun checkBounded(text: Component) {
        for (target in targets) {
            assertEquals(target == text.string, target == text.getString(target.length + 1), "'${text.string}' vs $target")
        }
    }

    private val tricky = listOf(
        parts("Dinnerbone"), parts("Grumm"), parts("Toast"), parts("jeb_"),
        parts("§cDinnerbone"), parts("§CDinnerbone"), parts("§KGrumm"), parts("§rjeb_§r"),
        parts("§"), parts("§", "cToast"), parts("Toa", "§", "lst"), parts("§§cToast"),
        parts("§zToast"), parts("Toast§"), parts("Toast§z"), parts("§KToast"), parts("§ſToast"),
        parts("Dinner", "bone"), parts("Dinnerbone2"), parts("Dinnerbon"), parts(""), parts("", "", "Grumm", ""),
        parts("jeb"), parts("jeb_", "_"), parts("Toast", "§r"), parts("§s§Toast"),
        Component.translatable("Dinnerbone"), Component.literal("Grumm").withStyle(ChatFormatting.BOLD),
    )

    @Test
    fun strippedMatchesVanillaOnTrickyNames() = tricky.forEach(::checkStripped)

    @Test
    fun strippedMatchesVanillaForEveryCharAroundSectionSign() {
        for (c in Char.MIN_VALUE..Char.MAX_VALUE) {
            checkStripped(parts("§$c", "Toast"))
            checkStripped(parts("To§", "${c}ast"))
            checkStripped(parts("Toast§$c"))
        }
    }

    @Test
    fun boundedStringMatchesFullString() = tricky.forEach(::checkBounded)
}
//?}
