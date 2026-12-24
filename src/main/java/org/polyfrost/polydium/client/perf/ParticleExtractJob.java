package org.polyfrost.polydium.client.perf;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The claim, wait and join part of a parallel particle extraction (ParticleParallelExtract.Job), without game types so it
 * can be tested. Chunks are claimed once from a shared counter by whichever thread gets to one first; {@link #finish}
 * runs once, on the render thread, and always leaves the job's inputs and scratch output empty, so nothing it held can be
 * extracted or appended again.
 */
public abstract class ParticleExtractJob implements Runnable {
    private final int chunks;
    private final AtomicInteger next = new AtomicInteger(), finished = new AtomicInteger();
    private volatile Throwable failure;
    private boolean done;

    protected ParticleExtractJob(int chunks) {
        this.chunks = chunks;
    }

    /** Extracts one chunk into its own scratch output; on any thread. */
    protected abstract void extract(int chunk) throws Throwable;

    /** Appends one finished chunk's output to the real state; render thread, in chunk order. */
    protected abstract void append(int chunk);

    /** Drops what {@link #append} already added, after an append failed part way. */
    protected abstract void discard();

    /** Empties the chunks' inputs and scratch outputs. Runs once, last, whatever happened. */
    protected abstract void cleanup();

    @Override
    public final void run() {
        for (int chunk; (chunk = this.next.getAndIncrement()) < this.chunks; ) {
            try {
                this.extract(chunk);
            } catch (Throwable t) {
                if (this.failure == null) this.failure = t;
            } finally {
                this.finished.incrementAndGet();
            }
        }
    }

    /** Waits for chunks other threads claimed and are still extracting: at most about one chunk's time. */
    public final void await() {
        for (int spins = 0; this.finished.get() < this.chunks; spins++) {
            if (spins < 4096) Thread.onSpinWait();
            else Thread.yield();
        }
    }

    /**
     * Hands the job to {@code workers} pool threads. If the pool refuses one part way, the workers it already took are
     * waited for, nothing is appended, and the refusal is thrown.
     */
    public final void launch(Executor pool, int workers) {
        try {
            for (int t = 0; t < workers; t++) {
                pool.execute(this);
            }
        } catch (Throwable t) {
            this.failure = t;
            this.finish();
        }
    }

    /**
     * Helps with unclaimed chunks, waits for the claimed ones, then appends every chunk in order. A failed chunk appends
     * nothing, a failed append discards what it added; either is thrown after cleanup. A second call does nothing.
     */
    public final void finish() {
        if (this.done) return;
        this.done = true;
        Throwable failure;
        try {
            this.run();
            this.await();
            failure = this.failure;
            if (failure == null) {
                try {
                    for (int t = 0; t < this.chunks; t++) {
                        this.append(t);
                    }
                } catch (Throwable t) {
                    failure = t;
                    try {
                        this.discard();
                    } catch (Throwable d) {
                        t.addSuppressed(d);
                    }
                }
            }
        } finally {
            this.cleanup();
        }
        if (failure instanceof RuntimeException e) throw e;
        if (failure instanceof Error e) throw e;
        if (failure != null) throw new RuntimeException(failure);
    }
}
