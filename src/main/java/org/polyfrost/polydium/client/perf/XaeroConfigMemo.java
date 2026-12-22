package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

import java.util.concurrent.atomic.AtomicInteger;

/** Effective option values of one config manager. Render thread only; a new frame or tick clears it. */
public final class XaeroConfigMemo {
    private static final AtomicInteger CHANGES = new AtomicInteger();

    private final Reference2ObjectOpenHashMap<Object, Object> values = new Reference2ObjectOpenHashMap<>();
    private long frame = -1;
    private long tick = -1;
    private int changes;
    private boolean inLevel;
    private boolean hasPlayer;

    public static void configChanged() {
        CHANGES.incrementAndGet();
    }

    public Object get(Object option, long frame, long tick, boolean inLevel, boolean hasPlayer) {
        int changes = CHANGES.get();
        if (frame != this.frame || tick != this.tick || changes != this.changes || inLevel != this.inLevel || hasPlayer != this.hasPlayer) {
            this.values.clear();
            this.frame = frame;
            this.tick = tick;
            this.changes = changes;
            this.inLevel = inLevel;
            this.hasPlayer = hasPlayer;
            return null;
        }
        return this.values.get(option);
    }

    public void put(Object option, Object value) {
        if (value != null && this.changes == CHANGES.get()) {
            this.values.put(option, value);
        }
    }
}
