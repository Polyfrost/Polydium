package org.polyfrost.polydium.client.perf

import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicInteger

/**
 * The claim, wait and join part of a parallel particle extraction ([ParticleParallelExtract.Job]), without game types so it
 * can be tested. Chunks are claimed once from a shared counter by whichever thread gets to one first; [finish]
 * runs once, on the render thread, and always leaves the job's inputs and scratch output empty, so nothing it held can be
 * extracted or appended again.
 */
abstract class ParticleExtractJob protected constructor(private val chunks: Int) : Runnable {
    private val next = AtomicInteger()
    private val finished = AtomicInteger()

    @Volatile private var failure: Throwable? = null

    private var done = false

    /**
     * Extracts one chunk into its own scratch output; on any thread.
     */
    protected abstract fun extract(chunk: Int)

    /**
     * Appends one finished chunk's output to the real state; render thread, in chunk order.
     */
    protected abstract fun append(chunk: Int)

    /**
     * Drops what [append] already added, after an append failed part way.
     */
    protected abstract fun discard()

    /**
     * Empties the chunks' inputs and scratch outputs. Runs once, last, whatever happened.
     */
    protected abstract fun cleanup()

    final override fun run() {
        while (true) {
            val chunk = this.next.getAndIncrement()
            if (chunk >= this.chunks) break
            try {
                this.extract(chunk)
            } catch (t: Throwable) {
                if (this.failure == null) this.failure = t
            } finally {
                this.finished.incrementAndGet()
            }
        }
    }

    /**
     * Waits for chunks other threads claimed and are still extracting: at most about one chunk's time.
     */
    fun await() {
        var spins = 0
        while (this.finished.get() < this.chunks) {
            if (spins < 4096) Thread.onSpinWait()
            else Thread.`yield`()
            spins++
        }
    }

    /**
     * Hands the job to `workers` pool threads. If the pool refuses one part way, the workers it already took are
     * waited for, nothing is appended, and the refusal is thrown.
     */
    fun launch(pool: Executor, workers: Int) {
        try {
            repeat(workers) { pool.execute(this) }
        } catch (t: Throwable) {
            this.failure = t
            this.finish()
        }
    }

    /**
     * Helps with unclaimed chunks, waits for the claimed ones, then appends every chunk in order. A failed chunk appends
     * nothing, a failed append discards what it added; either is thrown after cleanup. A second call does nothing.
     */
    fun finish() {
        if (this.done) return
        this.done = true
        val failure = try {
            this.run()
            this.await()
            this.failure ?: this.appendAll()
        } finally {
            this.cleanup()
        }
        if (failure is RuntimeException || failure is Error) throw failure
        if (failure != null) throw IllegalStateException(failure)
    }

    private fun appendAll(): Throwable? {
        try {
            for (t in 0 until this.chunks) {
                this.append(t)
            }
            return null
        } catch (t: Throwable) {
            try {
                this.discard()
            } catch (d: Throwable) {
                t.addSuppressed(d)
            }
            return t
        }
    }
}
