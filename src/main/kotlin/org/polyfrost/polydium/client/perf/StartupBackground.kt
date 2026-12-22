package org.polyfrost.polydium.client.perf

import com.mojang.datafixers.DSL
import java.util.concurrent.CompletableFuture
import java.util.function.Function

object StartupBackground {
    @Volatile private var crashReportPreload: CompletableFuture<Void>? = null

    @JvmStatic fun optimizeDataFixers(types: Set<DSL.TypeReference>, optimize: Function<Set<DSL.TypeReference>, CompletableFuture<*>>): CompletableFuture<*> {
        val started = CompletableFuture<CompletableFuture<*>>()

        Thread.ofPlatform().daemon().name("Polydium DataFixers").start {
            try {
                started.complete(optimize.apply(types))
            } catch (throwable: Throwable) {
                started.completeExceptionally(throwable)
                throw throwable
            }
        }
        return started.thenCompose { optimized -> optimized.thenApply { result -> result } }
    }

    @JvmStatic fun preloadCrashReport(preload: Runnable) {
        val done = CompletableFuture<Void>()
        crashReportPreload = done
        Thread.ofPlatform().daemon().name("Polydium Crash Report Preload").start {
            try {
                // Vanilla's preload must create the dummy throwable so crash reporters recognize it by its top frame
                preload.run()
                done.complete(null)
            } catch (throwable: Throwable) {
                done.completeExceptionally(throwable)
            }
        }
    }

    @JvmStatic fun awaitCrashReportPreload() {
        val done = crashReportPreload
        if (done != null) {
            crashReportPreload = null
            done.join()
        }
    }
}
