package org.polyfrost.polydium.compat

import java.util.concurrent.CompletableFuture

interface BobbyClosableStorage {
    fun `polydium$orClosed`(sync: CompletableFuture<Void>): CompletableFuture<Void>
}
