package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
public interface ShaderIncludesDigest {
    default byte[] polydium$includesDigest() {
        throw new UnsupportedOperationException();
    }

    default void polydium$setIncludesDigest(byte[] digest) {
        throw new UnsupportedOperationException();
    }
}
//?}
