package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.HashCommon;

import java.nio.ByteBuffer;

public final class MeshHashes {
    /** No mesh. */
    public static final long EMPTY = 0;
    /** A mesh that was not hashed. It never matches anything. */
    public static final long UNKNOWN = 1;

    private MeshHashes() {
    }

    public static long of(ByteBuffer vertices, int[] segments) {
        int length = vertices.limit();
        long hash = HashCommon.mix(length + 1L);

        for (int segment : segments)
            hash = HashCommon.mix(hash ^ segment);

        int offset = 0;

        for (; offset <= length - Long.BYTES; offset += Long.BYTES)
            hash = HashCommon.mix(hash ^ vertices.getLong(offset));

        for (; offset < length; offset++)
            hash = HashCommon.mix(hash ^ vertices.get(offset));

        return hash == EMPTY || hash == UNKNOWN ? -1 : hash;
    }

    public static boolean matches(long stored, long mesh) {
        return mesh != UNKNOWN && stored == mesh;
    }

    public interface Mesh {
        long polydium$getMeshHash();

        void polydium$setMeshHash(long hash);
    }

    public interface Storage {
        long polydium$getMeshHash(int section);

        void polydium$setMeshHash(int section, long hash);
    }
}
