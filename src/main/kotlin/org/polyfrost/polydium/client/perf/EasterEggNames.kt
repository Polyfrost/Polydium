package org.polyfrost.polydium.client.perf

//? if < 26.4 {
/*import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.PlainTextContents
//? if >= 1.21.10 {
import java.util.Optional
import net.minecraft.network.chat.FormattedText
//?}

object EasterEggNames {
    // most names are one piece of text, which can be compared without building a new string
    @JvmStatic fun literal(name: Component): String? {
        val contents = name.contents
        return if (contents is PlainTextContents && name.siblings.isEmpty()) contents.text() else null
    }

    //? if >= 1.21.10 {
    private const val LONGEST = "Dinnerbone".length

    // stops at the first part that makes the name too long to match; 26.4's getString(limit) also copies a piece of that part
    @JvmStatic fun start(name: Component, longestMatch: Int): String {
        val literal = literal(name)
        if (literal != null) {
            return literal
        }
        // only mods check for longer names
        if (longestMatch > LONGEST) {
            return name.string
        }
        val text = StringBuilder()
        name.visit { part ->
            text.append(part)
            if (text.length > LONGEST) FormattedText.STOP_ITERATION else Optional.empty()
        }
        return text.toString()
    }
    //?}
}
*///?}
