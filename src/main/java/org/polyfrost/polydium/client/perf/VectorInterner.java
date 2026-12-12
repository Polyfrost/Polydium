package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.HashCommon;
import org.joml.Vector3fc;

import java.util.concurrent.ConcurrentHashMap;

public final class VectorInterner {
    private final ConcurrentHashMap<Key, Vector3fc> vectors = new ConcurrentHashMap<>();

    public Vector3fc intern(Vector3fc v) {
        Key key = new Key(Float.floatToIntBits(v.x()), Float.floatToIntBits(v.y()), Float.floatToIntBits(v.z()));
        Vector3fc existing = vectors.get(key);
        if (existing != null) return existing;
        existing = vectors.putIfAbsent(key, v);
        return existing != null ? existing : v;
    }

    private static final class Key {
        private final int x;
        private final int y;
        private final int z;
        private final int hash;

        private Key(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            long h = HashCommon.mix(((long) x << 32) | (y & 0xFFFFFFFFL)) + z * 0x9E3779B97F4A7C15L;
            this.hash = (int) (HashCommon.mix(h) >>> 32);
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && k.x == x && k.y == y && k.z == z;
        }
    }
}
