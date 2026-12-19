package org.polyfrost.polydium.client.perf;

public final class LegacyQuadSort {
    private LegacyQuadSort() {
    }

    public static int descendingKey(float key) {
        int bits = Float.floatToRawIntBits(key + 0.0F);
        return ~(bits ^ (bits >> 31 & Integer.MAX_VALUE));
    }

    public static int[] order(int[] keys, int length) {
        int[] perm = new int[length];
        for (int index = 0; index < length; index++) {
            perm[index] = index;
        }
        QuadSort.sortSmall(perm, keys);
        return perm;
    }
}
