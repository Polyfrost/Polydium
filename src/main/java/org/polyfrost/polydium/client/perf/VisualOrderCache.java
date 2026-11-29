package org.polyfrost.polydium.client.perf;

import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;

import java.util.LinkedHashMap;
import java.util.Map;

public final class VisualOrderCache {
    public static final int LIMIT = Integer.getInteger("polydium.visualOrderCache", 4096);
    private static final int MAX_LENGTH = 256;
    private static final long MAX_AGE_NANOS = 1_000_000_000L;
    private static final long MIN_AGE_NANOS = 500_000_000L;

    private static final LinkedHashMap<String, Slot> ENTRIES = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Slot> eldest) {
            return this.size() > LIMIT;
        }
    };
    private static Language language;
    private static long frame = -1;
    private static long now;
    private static int used;

    private VisualOrderCache() {
    }

    public static FormattedCharSequence get(Language current, String text) {
        if (PerfClock.frame != frame) {
            frame = PerfClock.frame;
            now = System.nanoTime();
            used = 0;
        }
        if (current != language) {
            ENTRIES.clear();
            language = current;
            used = 0;
            return null;
        }
        Slot slot = text.length() > MAX_LENGTH ? null : ENTRIES.get(text);
        if (slot == null) {
            return null;
        }
        if (slot.frame != frame) {
            slot.frame = frame;
            used++;
        }
        return now - slot.expires < 0L ? slot.sequence : null;
    }

    public static FormattedCharSequence put(String text, FormattedCharSequence sequence) {
        if (text.length() > MAX_LENGTH) {
            return sequence;
        }
        Slot slot = ENTRIES.get(text);
        if (slot != null) {
            slot.sequence = sequence;
            slot.expires = expiry(text);
        } else if (used < LIMIT) {
            used++;
            ENTRIES.put(text, new Slot(sequence, frame, expiry(text)));
        }
        return sequence;
    }

    private static long expiry(String text) {
        return now + MIN_AGE_NANOS + Math.floorMod(text.hashCode() * 0x9E3779B97F4A7C15L, MAX_AGE_NANOS - MIN_AGE_NANOS);
    }

    private static final class Slot {
        private FormattedCharSequence sequence;
        private long frame;
        private long expires;

        private Slot(FormattedCharSequence sequence, long frame, long expires) {
            this.sequence = sequence;
            this.frame = frame;
            this.expires = expires;
        }
    }
}
