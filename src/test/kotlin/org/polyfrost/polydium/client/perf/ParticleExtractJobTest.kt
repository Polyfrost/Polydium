package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicIntegerArray

class ParticleExtractJobTest {
    private open class Recording(val chunks: Int) : ParticleExtractJob(chunks) {
        val extracted = AtomicIntegerArray(chunks)
        val appended: MutableList<Int> = Collections.synchronizedList(mutableListOf())
        val discards = AtomicInteger()
        val cleanups = AtomicInteger()

        override fun extract(chunk: Int) {
            extracted.incrementAndGet(chunk)
        }

        override fun append(chunk: Int) {
            assertEquals(1, extracted.get(chunk), "chunk $chunk appended before it was extracted once")
            appended += chunk
        }

        override fun discard() {
            discards.incrementAndGet()
        }

        override fun cleanup() {
            cleanups.incrementAndGet()
        }

        fun extractedOnce() = (0 until chunks).all { extracted.get(it) == 1 }
    }

    /**
     * Runs each task on a new thread that only starts after [delayMs], like a pool thread that hasn't woken yet.
     */
    private class Late(private val delayMs: Long) : Executor {
        val threads = mutableListOf<Thread>()
        override fun execute(command: Runnable) {
            threads += Thread { Thread.sleep(delayMs); command.run() }.apply { start() }
        }
    }

    @Test
    fun `the joining thread does the work of workers that have not started`() {
        val job = Recording(8)
        val waiting = mutableListOf<Runnable>()
        job.launch({ waiting += it }, 3)
        job.finish()
        assertTrue(job.extractedOnce())
        assertEquals((0 until 8).toList(), job.appended)
        assertEquals(1, job.cleanups.get())
        assertEquals(3, waiting.size)
        waiting.forEach { it.run() } // they wake to find no chunk left
        assertTrue(job.extractedOnce())
    }

    @Test
    fun `the join waits for a chunk a slow worker is still extracting`() {
        val started = CountDownLatch(1)
        val job = object : Recording(4) {
            override fun extract(chunk: Int) {
                if (Thread.currentThread().name == "slow") {
                    started.countDown()
                    Thread.sleep(150)
                }
                super.extract(chunk)
            }
        }
        val worker = Thread(job, "slow").apply { start() }
        assertTrue(started.await(5, TimeUnit.SECONDS))
        job.finish()
        assertTrue(job.extractedOnce())
        assertEquals((0 until 4).toList(), job.appended)
        worker.join()
    }

    @Test
    fun `a second join does nothing`() {
        val job = Recording(3)
        job.finish()
        job.finish()
        assertEquals(listOf(0, 1, 2), job.appended)
        assertEquals(1, job.cleanups.get())
    }

    @Test
    fun `a failed chunk appends nothing and still cleans up`() {
        val boom = IllegalStateException("chunk 2")
        val job = object : Recording(4) {
            override fun extract(chunk: Int) {
                super.extract(chunk)
                if (chunk == 2) throw boom
            }
        }
        assertSame(boom, assertThrows(IllegalStateException::class.java) { job.finish() })
        assertTrue(job.appended.isEmpty())
        assertEquals(0, job.discards.get())
        assertEquals(1, job.cleanups.get())
        job.finish() // never replays
        assertEquals(1, job.cleanups.get())
    }

    @Test
    fun `a failed append discards what it added and cleans up`() {
        val boom = IllegalStateException("append 1")
        val job = object : Recording(3) {
            override fun append(chunk: Int) {
                if (chunk == 1) throw boom
                super.append(chunk)
            }
        }
        assertSame(boom, assertThrows(IllegalStateException::class.java) { job.finish() })
        assertEquals(1, job.discards.get())
        assertEquals(1, job.cleanups.get())
    }

    @Test
    fun `a refused launch drains the worker already taken and appends nothing`() {
        val job = Recording(6)
        val late = Late(100)
        val refusing = object : Executor {
            var taken = 0
            override fun execute(command: Runnable) {
                if (taken++ == 1) throw RejectedExecutionException("full")
                late.execute(command)
            }
        }
        assertThrows(RejectedExecutionException::class.java) { job.launch(refusing, 3) }
        assertTrue(job.extractedOnce()) // the joining thread took what the accepted worker had not
        assertTrue(job.appended.isEmpty())
        assertEquals(1, job.cleanups.get())
        late.threads.forEach { it.join() }
        assertTrue(job.extractedOnce())
        job.finish()
        assertEquals(1, job.cleanups.get())
    }
}
