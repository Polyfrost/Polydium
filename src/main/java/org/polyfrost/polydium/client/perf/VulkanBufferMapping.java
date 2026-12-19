package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
public interface VulkanBufferMapping {
    default boolean polydium$isPersistentlyMapped() {
        throw new UnsupportedOperationException();
    }
}
//?}
