package org.polyfrost.polydium.client.perf;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Distant Horizons waits on the render thread for its worker pool to finish, while the workers wait on uploads
 * that only the render thread runs. The signal completes once the pool is told to stop, so workers can leave.
 */
public final class DhShutdown {
    private static volatile CompletableFuture<Void> signal = new CompletableFuture<>();

    private DhShutdown() {
    }

    public static void poolCreated() {
        signal = new CompletableFuture<>();
    }

    public static void poolStopping() {
        signal.complete(null);
    }

    public static boolean stopping() {
        return signal.isDone();
    }

    /** Returns false if the pool stopped before the upload finished. */
    public static boolean awaitUpload(CompletableFuture<?> upload) {
        CompletableFuture.anyOf(upload, signal).handle((result, error) -> null).join();
        return upload.isDone();
    }

    public static void sleep(long millis) throws InterruptedException {
        try {
            signal.get(millis, TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException ignored) {
            // the full pause passed
        }
    }
}
