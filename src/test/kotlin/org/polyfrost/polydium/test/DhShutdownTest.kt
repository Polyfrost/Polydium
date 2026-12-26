package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.DhShutdown
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class DhShutdownTest {
    @Test
    fun `stopping the pool ends waits, and a new pool waits again`() {
        DhShutdown.poolCreated()
        assertFalse(DhShutdown.stopping())
        assertTrue(awaitUpload(CompletableFuture.completedFuture(Unit)).get(10, TimeUnit.SECONDS))
        assertTrue(awaitUpload(CompletableFuture.failedFuture(IllegalStateException())).get(10, TimeUnit.SECONDS))

        val upload = awaitUpload(CompletableFuture())
        val sleep = CompletableFuture.runAsync { DhShutdown.sleep(Long.MAX_VALUE) }
        DhShutdown.poolStopping()
        assertTrue(DhShutdown.stopping())
        assertFalse(upload.get(10, TimeUnit.SECONDS))
        sleep.get(10, TimeUnit.SECONDS)

        DhShutdown.poolCreated()
        assertFalse(DhShutdown.stopping())
    }

    private fun awaitUpload(upload: CompletableFuture<Unit>) = CompletableFuture.supplyAsync { DhShutdown.awaitUpload(upload) }
}
