package org.polyfrost.polydium.client.perf

//? if < 1.21.10 {
/*import net.minecraft.network.chat.Component

object EasterEggNames {
    // color codes don't count toward the compared name, so a name with one near the start still needs all of its text
    @JvmStatic fun bounded(name: Component, longestMatch: Int): String? {
        val start = name.getString(longestMatch + 1)
        return if (start.indexOf('§') < 0) start else null
    }
}
*///?}
