package org.polyfrost.polydium.client.fix

//? if >= 1.21.8 && < 26.3 {
/*import java.util.Locale

object IntelGen7 {
    /^*
     * The last Gen7 driver for Windows is 10.18.10, which newer GPUs also named plain "HD Graphics" don't use.
     ^/
    @JvmStatic fun matches(vendor: String, renderer: String, version: String): Boolean {
        if (!vendor.contains("intel", ignoreCase = true) || !version.contains(" - Build "))
            return false
        val name = renderer.lowercase(Locale.ROOT)
        return name.contains("hd graphics 2500") || name.contains("hd graphics 4000") || name.contains("hd graphics p4000") || name.contains("hd graphics (byt)") ||
            (name.endsWith(" hd graphics") && version.contains(" - Build 10.18.10."))
    }
}
*///?}
