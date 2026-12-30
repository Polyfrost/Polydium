package org.polyfrost.polydium.compat

//? if languagereload {
/*import java.util.LinkedList
import jerozgen.languagereload.LanguageReload
import jerozgen.languagereload.config.Config
import net.minecraft.locale.Language

object LanguageReloadSync {
    @JvmStatic fun sync(language: String) {
        if (LanguageReload.shouldSetSystemLanguage)
            return

        val config = Config.getInstance()
        if (config.language == language)
            return

        config.previousLanguage = config.language
        config.previousFallbacks = config.fallbacks
        config.language = language
        config.fallbacks = LinkedList()
        if (language != Language.DEFAULT)
            config.fallbacks.add(Language.DEFAULT)
    }
}
*///?}
