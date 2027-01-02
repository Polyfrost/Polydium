package org.polyfrost.polydium.client.perf

import org.polyfrost.polydium.client.minecraftOrNull

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.api.device.GpuSurface
import com.mojang.renderpearl.api.device.SurfaceException
import com.mojang.renderpearl.backend.vulkan.VulkanQueue
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanQueue
import org.polyfrost.polydium.vulkan.compat.GpuDeviceLossException
import org.polyfrost.polydium.vulkan.compat.GpuSurface
import net.minecraft.client.Minecraft
*///?}
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.KHRSwapchain
import org.lwjgl.vulkan.VkPresentInfoKHR
import org.lwjgl.vulkan.VkQueue
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler

import java.util.Optional
import java.util.concurrent.locks.LockSupport

object PresentThread {
    private const val SPINS = 1024
    private val PRESENT_JOB: Runnable = Runnable { presentHandedOff() }

    @Volatile private var worker: Thread? = null

    @Volatile private var running = false

    @Volatile private var job: Runnable? = null

    @Volatile private var waiting: Thread? = null

    @Volatile private var workerParked = false

    @Volatile private var failure: Throwable? = null
    private var armed: GpuSurface? = null
    private var captured: Runnable? = null
    private var capturing = false
    private var handedOff = false

    @JvmField var vulkanSurface = false
    private var handedSubmission: VulkanQueue.Submission? = null
    private var handedPresent: Runnable? = null
    private var handedFrame = -1L

    @JvmStatic fun arm(frameSurface: GpuSurface) {
        if (armed != null)
            error("The frame present is already armed")

        armed = frameSurface
        handedOff = false
    }

    @JvmStatic fun isHandedOff(): Boolean = handedOff

    @JvmStatic fun takeHandedOff(): Boolean {
        val was = handedOff

        handedOff = false

        return was
    }

    @JvmStatic fun disarm() {
        armed = null
    }

    @JvmStatic fun isArmed(): Boolean = armed != null

    fun interface Discard {
        fun `polydium$discardAcquired`()
    }

    interface EarlyAcquire {
        fun `polydium$acquireEarly`()

        fun `polydium$hasEarlyAcquire`(): Boolean
    }

    //? if >= 26.2 {
    fun interface TryAcquire {
        @Throws(SurfaceException::class)
        fun `polydium$tryAcquire`(): Boolean
    }
    //?}

    fun interface SwapchainRelease {
        fun `polydium$releaseSwapchain`()
    }

    @JvmStatic fun canDeferAcquire(surface: GpuSurface): Boolean {
        val config = surface.currentConfiguration()

        return vulkanSurface && config.isPresent && isUncapped(config.get().presentMode)
    }

    @JvmStatic fun isUncapped(mode: GpuSurface.PresentMode): Boolean = mode == GpuSurface.PresentMode.IMMEDIATE || mode == GpuSurface.PresentMode.MAILBOX

    @JvmStatic fun handOff(submission: VulkanQueue.Submission) {
        val surface = armed ?: error("The frame present is not armed")

        armed = null
        capturing = true

        try {
            surface.present()
        } finally {
            capturing = false
        }

        val present = captured

        captured = null

        if (present == null)
            error("The surface did not hand over its present")

        handedOff = true

        drain()

        VulkanHooks.frameHandedOff()

        handedFrame = if (GpuProfileFlag.ENABLED) GpuProfiler.presentHandedOff() else -1L

        if (!FramePath.frameUsesWorker()) {
            submission.close()
            present.run()
            return
        }

        var thread: Thread? = worker

        if (thread == null) {
            running = true
            thread = Thread.ofPlatform().name("Polydium Present").daemon().priority(Thread.MAX_PRIORITY).start { work() }
            worker = thread
        }

        handedSubmission = submission
        handedPresent = present
        job = PRESENT_JOB

        if (workerParked)
            LockSupport.unpark(thread)
    }

    @JvmStatic fun isWorker(): Boolean = Thread.currentThread() === worker

    @JvmStatic fun isCapturing(): Boolean = capturing

    @JvmStatic fun capture(present: Runnable) {
        if (captured != null)
            error("A present was already captured for this frame")

        captured = present
    }

    @JvmStatic fun queuePresent(queue: VkQueue, semaphore: Long, swapchain: Long, imageIndex: Int): Int {
        val stack = MemoryStack.stackPush()
        try {
            val presentInfo = VkPresentInfoKHR.calloc(stack).`sType$Default`()
            presentInfo.pWaitSemaphores(stack.longs(semaphore))
            presentInfo.swapchainCount(1)
            presentInfo.pSwapchains(stack.longs(swapchain))
            presentInfo.pImageIndices(stack.ints(imageIndex))

            VulkanHooks.beforePresent(queue, presentInfo, stack)

            val start = if (GpuProfileFlag.ENABLED) GpuProfiler.presentStart() else 0L
            val result = KHRSwapchain.vkQueuePresentKHR(queue, presentInfo)

            if (GpuProfileFlag.ENABLED)
                GpuProfiler.presentWait(start, true, handedFrame)

            VulkanHooks.afterPresent(queue, presentInfo, result, stack)

            return result
        } finally {
            stack.close()
        }
    }

    @JvmStatic fun drain() {
        if (Thread.currentThread() === worker)
            return

        await()

        val thrown = failure

        if (thrown == null)
            return

        failure = null

        //? if < 26.2 {
        /*if (thrown is GpuDeviceLossException) {
            minecraftOrNull()?.stop()
        }
        *///?}

        if (thrown is RuntimeException)
            throw thrown

        if (thrown is Error)
            throw thrown

        throw IllegalStateException("The present thread failed", thrown)
    }

    @JvmStatic fun await() {
        if (Thread.currentThread() === worker)
            return

        var spins = 0

        while (job != null) {
            if (spins < SPINS) {
                spins++
                Thread.onSpinWait()
                continue
            }

            waiting = Thread.currentThread()

            if (job != null)
                LockSupport.parkNanos(PresentThread::class.java, 1_000_000L)

            waiting = null
        }
    }

    @JvmStatic fun stop() {
        val thread = worker

        if (thread == null) {
            drain()

            return
        }

        try {
            drain()
        } finally {
            running = false
            LockSupport.unpark(thread)

            var interrupted = false

            while (thread.isAlive) {
                try {
                    thread.join()
                } catch (exception: InterruptedException) {
                    interrupted = true
                }
            }

            worker = null

            if (interrupted)
                Thread.currentThread().interrupt()
        }
    }

    @JvmStatic private fun work() {
        while (running) {
            val next = job

            if (next == null) {
                workerParked = true

                if (job == null && running)
                    LockSupport.park(PresentThread::class.java)

                workerParked = false
                continue
            }

            try {
                next.run()
            } catch (thrown: Throwable) {
                failure = thrown
            }

            job = null

            val parked = waiting

            if (parked != null)
                LockSupport.unpark(parked)
        }
    }

    @JvmStatic private fun presentHandedOff() {
        val submission = handedSubmission
        val present = handedPresent

        handedSubmission = null
        handedPresent = null

        VulkanHooks.presentingHandedOffFrame()
        submission?.close()
        present?.run()
    }
}
//?}
