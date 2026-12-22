package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;

import java.util.function.Function;

public final class BufferSetPool implements Function<Object, Object> {
    public static final int MAX_POOLED = 256;

    private final ObjectArrayList<PooledSet> free = new ObjectArrayList<>();

    private static final class PooledSet extends ReferenceLinkedOpenHashSet<Object> {
        private transient boolean free;
    }

    @Override
    public Object apply(Object key) {
        return this.take();
    }

    public ReferenceLinkedOpenHashSet<Object> take() {
        if (this.free.isEmpty()) {
            return new PooledSet();
        }
        PooledSet set = this.free.pop();
        set.free = false;
        return set;
    }

    public void release(Object set) {
        if (!(set instanceof PooledSet pooled) || pooled.free || this.free.size() >= MAX_POOLED) {
            return;
        }
        pooled.clear();
        pooled.free = true;
        this.free.push(pooled);
    }

    public int pooled() {
        return this.free.size();
    }
}
