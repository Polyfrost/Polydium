package org.polyfrost.polydium.gl;

/**
 * Sampler object. Uses the same parameter fields as a texture so both share one sampler cache.
 */
final class GlSampler {
    final int name;
    final GlTexture parameters;

    GlSampler(int name) {
        this.name = name;
        this.parameters = new GlTexture(0);
    }
}
