package org.polyfrost.polydium.client.perf;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class NoChatReportsKeys {
    private static volatile CompletableFuture<Boolean> deferred;

    private NoChatReportsKeys() {
    }

    public static void defer(CompletableFuture<?> keyPair) {
        deferred = keyPair.thenApply(pair -> ((Optional<?>) pair).isPresent());
    }

    /** Waits for a deferred request, so the answer is never a guess. Null if nothing was deferred. */
    public static Boolean present() {
        CompletableFuture<Boolean> keys = deferred;
        return keys == null ? null : keys.join();
    }
}
