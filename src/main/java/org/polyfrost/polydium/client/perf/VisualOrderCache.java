package org.polyfrost.polydium.client.perf;

import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;

import java.util.LinkedHashMap;
import java.util.Map;

public final class VisualOrderCache {
    public static final int LIMIT = Integer.getInteger("polydium.visualOrderCache", 4096);
    private static final int MAX_LENGTH = 256;

    private static final LinkedHashMap<String, FormattedCharSequence> ENTRIES = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, FormattedCharSequence> eldest) {
            return this.size() > LIMIT;
        }
    };
    private static Language language;
    private static long frame = -1;
    private static int inserted;

    private VisualOrderCache() {
    }

    public static FormattedCharSequence get(Language current, String text) {
        if (current != language) {
            ENTRIES.clear();
            language = current;
            return null;
        }
        return text.length() > MAX_LENGTH ? null : ENTRIES.get(text);
    }

    public static FormattedCharSequence put(String text, FormattedCharSequence sequence) {
        if (text.length() > MAX_LENGTH) {
            return sequence;
        }
        if (PerfClock.frame != frame) {
            frame = PerfClock.frame;
            inserted = 0;
        }
        if (inserted < LIMIT) {
            inserted++;
            ENTRIES.put(text, sequence);
        }
        return sequence;
    }
}
