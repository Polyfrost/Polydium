package org.polyfrost.polydium.compat;

import net.minecraft.world.level.chunk.DataLayer;

public final class BobbyLightTaint {
    private BobbyLightTaint() {
    }

    public static DataLayer applyDelta(DataLayer original, int delta) {
        if (original.isDefinitelyHomogenous())
            return new DataLayer(clamp(original.get(0, 0, 0) + delta));

        byte[] lookup = new byte[256];
        for (int i = 0; i < 256; i++)
            lookup[i] = (byte) (clamp((i >> 4) + delta) << 4 | clamp((i & 15) + delta));

        byte[] source = original.getData();
        byte[] result = new byte[source.length];
        for (int i = 0; i < source.length; i++)
            result[i] = lookup[source[i] & 0xFF];
        return new DataLayer(result);
    }

    private static int clamp(int light) {
        return Math.min(Math.max(light, 0), 15);
    }
}
