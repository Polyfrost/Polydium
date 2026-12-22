package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Optional
import java.util.concurrent.CompletableFuture

class NoChatReportsKeysTest {
    @Test
    fun `an early read waits for the real answer`() {
        assertNull(NoChatReportsKeys.present())

        val request = CompletableFuture<Optional<String>>()
        NoChatReportsKeys.defer(request)
        val read = CompletableFuture.supplyAsync { NoChatReportsKeys.present() }
        request.complete(Optional.of("key"))
        assertEquals(true, read.join())

        NoChatReportsKeys.defer(CompletableFuture.completedFuture(Optional.empty<String>()))
        assertEquals(false, NoChatReportsKeys.present())
    }
}
