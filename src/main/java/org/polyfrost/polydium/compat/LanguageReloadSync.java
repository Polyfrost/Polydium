//? if languagereload {
package org.polyfrost.polydium.compat;

import jerozgen.languagereload.LanguageReload;
import jerozgen.languagereload.config.Config;
import net.minecraft.locale.Language;

import java.util.LinkedList;

/**
 * LanguageReload only syncs its config with the game language when the options load. Mods that set the language
 * through LanguageManager directly leave its language and fallbacks stale, and the next reload builds I18n from
 * them, so some keys show raw until a restart. This syncs the config at the start of every language reload.
 */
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
