//? if languagereload {
package org.polyfrost.polydium.compat;

import jerozgen.languagereload.LanguageReload;
import jerozgen.languagereload.config.Config;
import net.minecraft.locale.Language;

import java.util.LinkedList;

public final class LanguageReloadSync {
    private LanguageReloadSync() {
    }

    public static void sync(String language) {
        Config config = Config.getInstance();
        if (config.language.equals(language))
            return;

        LanguageReload.LOGGER.info("Game language ({}) and config language ({}) are different. Updating config", language, config.language);
        config.previousLanguage = config.language;
        config.previousFallbacks = config.fallbacks;
        config.language = language;
        config.fallbacks = new LinkedList<>();
        if (!language.equals(Language.DEFAULT))
            config.fallbacks.add(Language.DEFAULT);
        Config.save();
    }
}
//?}
