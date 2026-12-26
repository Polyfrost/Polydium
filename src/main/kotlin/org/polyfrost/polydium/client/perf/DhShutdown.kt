package org.polyfrost.polydium.client.perf

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Distant Horizons waits on the render thread for its worker pool to finish, while the workers wait on uploads
 * that only the render thread runs. The signal completes once the pool is told to stop, so workers can leave.
 */
object DhShutdown {
    @Volatile
    private var signal = CompletableFuture<Unit>()

    @JvmStatic
    fun poolCreated() {
        signal = CompletableFuture()
    }

    @JvmStatic
    fun poolStopping() {
        signal.complete(Unit)
    }

    @JvmStatic
    fun stopping(): Boolean = signal.isDone

    /** Returns false if the pool stopped before the upload finished. */
    @JvmStatic
    fun awaitUpload(upload: CompletableFuture<*>): Boolean {
        CompletableFuture.anyOf(upload, signal).handle { _, _ -> }.join()
        return upload.isDone
    }

    @JvmStatic
    @Throws(InterruptedException::class)
    fun sleep(millis: Long) {
        try {
            signal.get(millis, TimeUnit.MILLISECONDS)
        } catch (_: TimeoutException) {
            // the full pause passed
        }
    }
}
