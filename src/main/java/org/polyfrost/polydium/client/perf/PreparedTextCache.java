package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import org.polyfrost.polydium.compat.FontrastCompat;

import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import org.polyfrost.polydium.api.PolydiumText;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

// Geometry-cache idea ported from Argentum (TextBatcher), with permission from rdh.
public final class PreparedTextCache<V> {
    public static final int LIMIT = Integer.getInteger("polydium.preparedTextCache", 8192);
    private static final int MAX_LENGTH = 256;

    public static boolean cacheable(Style style) {
        return !style.isObfuscated() && !FontrastCompat.forcesObfuscation() /*? if >= 1.21.10 {*/&& style.getFont() instanceof FontDescription.Resource/*?}*/;
    }

    public static int renderHash(Style style) {
        TextColor color = style.getColor();
        int hash = color == null ? -1 : color.getValue();
        //? if >= 1.21.4 {
        Integer shadow = style.getShadowColor();
        hash = 31 * hash + (shadow == null ? 0 : shadow);
        //?}
        int flags = (style.isBold() ? 1 : 0) | (style.isItalic() ? 2 : 0) | (style.isUnderlined() ? 4 : 0)
                | (style.isStrikethrough() ? 8 : 0) | (style.isObfuscated() ? 16 : 0);
        return 31 * (31 * hash + flags) + style.getFont().hashCode();
    }

    public static boolean renderEquals(Style a, Style b) {
        if (a == b) {
            return true;
        }
        TextColor colorA = a.getColor();
        TextColor colorB = b.getColor();
        if (colorA != colorB && (colorA == null || colorB == null || colorA.getValue() != colorB.getValue())) {
            return false;
        }
        //? if >= 1.21.4 {
        if (!Objects.equals(a.getShadowColor(), b.getShadowColor())) {
            return false;
        }
        //?}
        return a.isBold() == b.isBold() && a.isItalic() == b.isItalic() && a.isUnderlined() == b.isUnderlined()
                && a.isStrikethrough() == b.isStrikethrough() && a.isObfuscated() == b.isObfuscated()
                && a.getFont().equals(b.getFont());
    }

    private static boolean sameStyle(Style a, Style b) {
        return renderEquals(a, b) && a.equals(b);
    }

    public interface Access {
        void polydium$enablePreparedTextCache();
    }

    public static final class Key {
        private int[] chars;
        private Object[] styles;
        private int length;
        private int x;
        private int y;
        private int color;
        private int background;
        private int flags;
        private int hash;

        public int length() {
            return this.length;
        }

        public int position(int index) {
            return this.chars[2 * index];
        }

        public int codePoint(int index) {
            return this.chars[2 * index + 1];
        }

        public Object style(int index) {
            return this.styles[index];
        }

        @Override
        public int hashCode() {
            return this.hash;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Key key) || this.hash != key.hash || this.length != key.length || this.x != key.x || this.y != key.y
                    || this.color != key.color || this.background != key.background || this.flags != key.flags) {
                return false;
            }
            for (int i = 0, end = 2 * this.length; i < end; i++) {
                if (this.chars[i] != key.chars[i]) {
                    return false;
                }
            }
            Object previous = null;
            Object previousOther = null;
            for (int i = 0; i < this.length; i++) {
                Object style = this.styles[i];
                Object otherStyle = key.styles[i];
                if (style == otherStyle || (style == previous && otherStyle == previousOther)) {
                    continue;
                }
                if (!sameStyle((Style) style, (Style) otherStyle)) {
                    return false;
                }
                previous = style;
                previousOther = otherStyle;
            }
            return true;
        }
    }

    private static final Object SEEN = new Object();
    private static final Reference2IntOpenHashMap<Object> HELD = new Reference2IntOpenHashMap<>();
    private static final Object MUTABLE = new Object();
    private static final ClassValue<Field[]> CAPTURED = new ClassValue<>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            if (type.getNestHost() != FormattedCharSequence.class) {
                return null;
            }
            try {
                Field[] fields = type.getDeclaredFields();
                for (Field field : fields) {
                    field.setAccessible(true);
                }
                return fields;
            } catch (Throwable t) {
                return null;
            }
        }
    };

    private record Seen(Object text, int x, int y, int color, int background, int flags) {
    }

    private static final class Slot<T> {
        private T value;
        private long frame;

        private Slot(T value, long frame) {
            this.value = value;
            this.frame = frame;
        }
    }

    private final int limit;
    private final LinkedHashMap<Key, Slot<V>> entries;
    private final LinkedHashMap<Seen, Slot<Object>> seen;
    private long frame = -1;
    private int entriesUsed;
    private int seenUsed;
    private Slot<Object> pending;
    private final Key scratch = new Key();
    private int generation;
    private int runHash;
    private Style lastStyle;

    public PreparedTextCache(int limit) {
        this.limit = limit;
        this.entries = lru(limit);
        this.seen = lru(limit);
        this.scratch.chars = new int[2 * MAX_LENGTH];
        this.scratch.styles = new Object[MAX_LENGTH];
    }

    private static <K, T> LinkedHashMap<K, Slot<T>> lru(int limit) {
        return new LinkedHashMap<>(64, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, Slot<T>> eldest) {
                if (this.size() <= limit) {
                    return false;
                }
                release(eldest.getValue().value);
                return true;
            }
        };
    }

    public static boolean held(Object value) {
        return HELD.containsKey(value);
    }

    private static void hold(Object value) {
        HELD.addTo(value, 1);
    }

    private static void release(Object value) {
        int count = HELD.getInt(value);
        if (count > 1) {
            HELD.put(value, count - 1);
        } else if (count == 1) {
            HELD.removeInt(value);
        }
    }

    @SuppressWarnings("unchecked")
    public V seen(Object text, float x, float y, int color, int background, int flags) {
        Seen key = new Seen(text, Float.floatToIntBits(x), Float.floatToIntBits(y), color, background, flags);
        Slot<Object> slot = this.seen.get(key);
        this.pending = null;
        if (slot == null) {
            if (this.seenUsed < this.limit) {
                this.seenUsed++;
                this.seen.put(key, new Slot<>(SEEN, this.frame));
            }
            return null;
        }
        if (slot.frame != this.frame) {
            slot.frame = this.frame;
            this.seenUsed++;
        }
        Object value = slot.value;
        if (value == SEEN) {
            slot.value = MUTABLE;
            if (immutable(text)) {
                this.pending = slot;
            }
        } else if (value != MUTABLE) {
            return (V) value;
        }
        return null;
    }

    public V remember(V value) {
        if (this.pending != null) {
            this.pending.value = value;
            this.pending = null;
            hold(value);
        }
        return value;
    }

    private static boolean immutable(Object value) {
        if (value instanceof String || value instanceof Style || value instanceof Integer || value instanceof PolydiumText.Immutable) {
            return true;
        }
        if (value instanceof ImmutableList<?> list) {
            for (Object element : list) {
                if (!immutable(element)) {
                    return false;
                }
            }
            return true;
        }
        if (!(value instanceof FormattedCharSequence)) {
            return false;
        }
        Field[] captured = CAPTURED.get(value.getClass());
        if (captured == null) {
            return false;
        }
        try {
            for (Field field : captured) {
                if (!Modifier.isStatic(field.getModifiers()) && !immutable(field.get(value))) {
                    return false;
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public void begin(int generation) {
        if (generation != this.generation) {
            this.entries.values().forEach(slot -> release(slot.value));
            this.seen.values().forEach(slot -> release(slot.value));
            this.entries.clear();
            this.seen.clear();
            this.generation = generation;
        }
        // Once a frame has touched every slot, more inserts only evict text the next frame needs, so every lookup
        // would miss and still pay for the insert. Past that point keep what's cached and let the rest go uncached.
        if (PerfClock.frame != this.frame) {
            this.frame = PerfClock.frame;
            this.entriesUsed = 0;
            this.seenUsed = 0;
        }
        this.scratch.length = 0;
        this.runHash = 0;
        this.lastStyle = null;
    }

    public boolean add(int position, Style style, int codePoint) {
        Key key = this.scratch;
        int length = key.length;
        if (length == MAX_LENGTH) {
            return false;
        }
        key.chars[2 * length] = position;
        key.chars[2 * length + 1] = codePoint;
        key.styles[length] = style;
        key.length = length + 1;
        Style lastStyle = this.lastStyle;
        if (lastStyle == null || !renderEquals(style, lastStyle)) {
            this.runHash = 31 * this.runHash + renderHash(style);
        }
        this.lastStyle = style;
        this.runHash = 31 * (31 * this.runHash + position) + codePoint;
        return true;
    }

    public V get(float x, float y, int color, int background, int flags) {
        Key key = this.scratch;
        key.x = Float.floatToIntBits(x);
        key.y = Float.floatToIntBits(y);
        key.color = color;
        key.background = background;
        key.flags = flags;
        key.hash = 31 * (31 * (31 * (31 * (31 * this.runHash + key.x) + key.y) + color) + background) + flags;
        Slot<V> slot = this.entries.get(key);
        if (slot == null) {
            return null;
        }
        if (slot.frame != this.frame) {
            slot.frame = this.frame;
            this.entriesUsed++;
        }
        return slot.value;
    }

    public Key miss() {
        Key scratch = this.scratch;
        Key key = new Key();
        key.chars = Arrays.copyOf(scratch.chars, 2 * scratch.length);
        key.styles = Arrays.copyOf(scratch.styles, scratch.length);
        key.length = scratch.length;
        key.x = scratch.x;
        key.y = scratch.y;
        key.color = scratch.color;
        key.background = scratch.background;
        key.flags = scratch.flags;
        key.hash = scratch.hash;
        return key;
    }

    public void put(Key key, V value) {
        if (this.entriesUsed < this.limit) {
            this.entriesUsed++;
            hold(value);
            Slot<V> old = this.entries.put(key, new Slot<>(value, this.frame));
            if (old != null) {
                release(old.value);
            }
        }
    }
}
