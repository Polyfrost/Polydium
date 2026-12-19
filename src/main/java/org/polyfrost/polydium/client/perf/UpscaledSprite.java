package org.polyfrost.polydium.client.perf;

public interface UpscaledSprite {
    default int polydium$upscale() {
        throw new UnsupportedOperationException();
    }

    default void polydium$setUpscale(int factor) {
        throw new UnsupportedOperationException();
    }
}
