package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
public interface PipelineUniforms {
    default String[] polydium$uniformNames() {
        throw new UnsupportedOperationException();
    }

    default int[] polydium$uniformSlots() {
        throw new UnsupportedOperationException();
    }

    default long polydium$validatedPass() {
        throw new UnsupportedOperationException();
    }

    default void polydium$validatedPass(long pass) {
        throw new UnsupportedOperationException();
    }
}
//?}
