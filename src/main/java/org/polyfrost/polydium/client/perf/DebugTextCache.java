package org.polyfrost.polydium.client.perf;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public final class DebugTextCache {
    private static final long INTERVAL_NANOS = Integer.getInteger("polydium.debugEntryCacheMs", 250) * 1_000_000L;

    private List<String> lines;
    private WeakReference<Object> level = new WeakReference<>(null);
    private long chunk;
    private int flags;
    private long at;
    private int fpsIndex = -1;

    public List<String> get(Object level, long chunk, int flags, long now, String fps) {
        List<String> lines = this.lines;
        if (lines == null || now - this.at >= INTERVAL_NANOS || chunk != this.chunk || flags != this.flags || !this.level.refersTo(level)) {
            return null;
        }
        List<String> copy = new ArrayList<>(lines);
        if (this.fpsIndex >= 0) {
            copy.set(this.fpsIndex, fps);
        }
        return copy;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public void put(List<String> lines, Object level, long chunk, int flags, long now, String fps) {
        this.lines = new ArrayList<>(lines);
        if (!this.level.refersTo(level)) {
            this.level = new WeakReference<>(level);
        }
        this.chunk = chunk;
        this.flags = flags;
        this.at = now;
        this.fpsIndex = -1;
        if (fps != null) {
            for (int i = 0, size = lines.size(); i < size; i++) {
                if (lines.get(i) == fps) {
                    this.fpsIndex = i;
                    break;
                }
            }
        }
    }
}
