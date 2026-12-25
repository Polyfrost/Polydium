package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

object BackgroundCleanup {
    private val EXECUTOR = Executors.newSingleThreadExecutor { task ->
        val thread = Thread(task, "Polydium background cleanup")
        thread.setDaemon(true)
        thread
    }

    @JvmStatic fun run(task: Runnable) {
        EXECUTOR.execute(task)
    }
}
//?}
