package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.IntIterator;

import java.util.BitSet;

public final class ViaFabricPlusGlyphs {
    private static volatile Keys keys = new Keys(new BitSet(), 0);

    private ViaFabricPlusGlyphs() {
    }

    /** Same answer as {@code map.containsKey(codePoint)} for a map that only grows. */
    public static boolean contains(Int2ObjectMap<?> map, int codePoint) {
        if (codePoint < 0) return map.containsKey(codePoint);
        Keys current = keys;
        if (current.mapSize != map.size()) keys = current = Keys.of(map);
        return current.codePoints.get(codePoint);
    }

    private record Keys(BitSet codePoints, int mapSize) {
        static Keys of(Int2ObjectMap<?> map) {
            BitSet codePoints = new BitSet();
            for (IntIterator iterator = map.keySet().iterator(); iterator.hasNext(); ) {
                int codePoint = iterator.nextInt();
                if (codePoint >= 0) codePoints.set(codePoint);
            }
            return new Keys(codePoints, map.size());
        }
    }
}
