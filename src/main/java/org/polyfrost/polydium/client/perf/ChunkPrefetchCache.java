package org.polyfrost.polydium.client.perf;

public interface ChunkPrefetchCache {
    default Object[] polydium$storedPrefetch() {
        throw new UnsupportedOperationException();
    }

    default int polydium$prefetchGeneration() {
        throw new UnsupportedOperationException();
    }

    default void polydium$setPrefetch(Object[] cullables, int generation) {
        throw new UnsupportedOperationException();
    }

    default Object[] polydium$prefetch(int generation) {
        return generation == this.polydium$prefetchGeneration() ? this.polydium$storedPrefetch() : null;
    }

    default void polydium$invalidatePrefetch() {
        this.polydium$setPrefetch(null, 0);
    }
}
