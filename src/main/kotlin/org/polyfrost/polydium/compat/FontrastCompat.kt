package org.polyfrost.polydium.compat

import org.polyfrost.polydium.client.perf.FontGeneration

object FontrastCompat {
    const val CONFIG_CLASS = "at.yedel.fontrast.config.FontrastConfig"

    @Volatile private var forcesObfuscation = false

    @JvmStatic fun forcesObfuscation(): Boolean = forcesObfuscation

    @JvmStatic fun configChanged(config: Any) {
        try {
            forcesObfuscation = config.javaClass.getMethod("isObfuscated", Boolean::class.java).invoke(config, false) as Boolean
        } catch (ignored: ReflectiveOperationException) {
            forcesObfuscation = false
        } catch (ignored: RuntimeException) {
            forcesObfuscation = false
        }
        FontGeneration.bump()
    }
}
