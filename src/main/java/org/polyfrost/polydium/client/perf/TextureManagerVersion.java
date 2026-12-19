package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
public interface TextureManagerVersion {

    default int polydium$getVersion() {
        throw new UnsupportedOperationException();
    }
}
//?}
