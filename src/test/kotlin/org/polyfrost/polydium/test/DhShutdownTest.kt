package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.DhShutdown
import java.util.concurrent.CompletableFuture

class DhShutdownTest {
    @Test
    fun `stopping the pool ends waits, and a new pool waits again`() {
        DhShutdown.poolCreated()
        assertFalse(DhShutdown.stopping())
        assertTrue(DhShutdown.awaitUpload(CompletableFuture.completedFuture(null)))
        assertTrue(DhShutdown.awaitUpload(CompletableFuture.failedFuture<Unit>(IllegalStateException())))

        DhShutdown.poolStopping()
        assertTrue(DhShutdown.stopping())
        assertFalse(DhShutdown.awaitUpload(CompletableFuture<Unit>()))
        DhShutdown.sleep(Long.MAX_VALUE)

        DhShutdown.poolCreated()
        assertFalse(DhShutdown.stopping())
    }
}
