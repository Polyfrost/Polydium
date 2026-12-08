package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.SurfaceException;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanQueue;
import org.polyfrost.polydium.vulkan.compat.GpuDeviceLossException;
import org.polyfrost.polydium.vulkan.compat.GpuSurface;
import org.polyfrost.polydium.vulkan.compat.SurfaceException;
import net.minecraft.client.Minecraft;
*///?}
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkQueue;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler;

import java.util.Optional;
import java.util.concurrent.locks.LockSupport;

public final class PresentThread {

    private static final int SPINS = 1024;
    private static final Runnable PRESENT_JOB = PresentThread::presentHandedOff;

    private static volatile Thread worker;
    private static volatile boolean running;
    private static volatile Runnable job;
    private static volatile Thread waiting;
    private static volatile boolean workerParked;
    private static volatile Throwable failure;
    private static GpuSurface armed;
    private static Runnable captured;
    private static boolean capturing;
    private static boolean handedOff;
    public static boolean vulkanSurface;
    private static VulkanQueue.Submission handedSubmission;
    private static Runnable handedPresent;
    private static long handedFrame = -1L;
    private static GpuSurface handedAcquire;
    private static boolean acquireAhead;
    private static boolean acquiringAhead;
    private static boolean acquiredAhead;
    private static SurfaceException aheadFailure;

    private PresentThread() {
    }

    public static void arm(GpuSurface frameSurface, boolean acquireNext) {
        if (armed != null)
            throw new IllegalStateException("The frame present is already armed");

        armed = frameSurface;
        acquireAhead = acquireNext;
        handedOff = false;
    }

    public static boolean isAcquiringAhead() {
        return acquiringAhead;
    }

    public static boolean takeAcquiredAhead() throws SurfaceException {
        if (!acquiringAhead)
            return false;

        drain();
        acquiringAhead = false;

        boolean acquired = acquiredAhead;
        SurfaceException thrown = aheadFailure;

        acquiredAhead = false;
        aheadFailure = null;

        if (thrown != null)
            throw thrown;

        return acquired;
    }

    public static boolean isHandedOff() {
        return handedOff;
    }

    public static boolean takeHandedOff() {
        boolean was = handedOff;

        handedOff = false;

        return was;
    }

    public static void disarm() {
        armed = null;
        acquireAhead = false;
    }

    public static boolean isArmed() {
        return armed != null;
    }

    public interface Discard {
        void polydium$discardAcquired();
    }

    public static boolean canDeferAcquire(GpuSurface surface) {
        Optional<GpuSurface.Configuration> config = surface.currentConfiguration();

        return vulkanSurface && config.isPresent() && isUncapped(config.get().presentMode());
    }

    public static boolean isUncapped(GpuSurface.PresentMode mode) {
        return mode == GpuSurface.PresentMode.IMMEDIATE || mode == GpuSurface.PresentMode.MAILBOX;
    }

    public static void handOff(VulkanQueue.Submission submission) {
        GpuSurface surface = armed;
        boolean acquireNext = acquireAhead;

        armed = null;
        acquireAhead = false;
        capturing = true;

        try {
            surface.present();
        } finally {
            capturing = false;
        }

        Runnable present = captured;

        captured = null;

        if (present == null)
            throw new IllegalStateException("The surface did not hand over its present");

        handedOff = true;

        drain();

        VulkanHooks.frameHandedOff();

        handedFrame = GpuProfileFlag.ENABLED ? GpuProfiler.presentHandedOff() : -1L;

        if (!FramePath.frameUsesWorker()) {
            submission.close();
            present.run();
            return;
        }

        Thread thread = worker;

        if (acquireNext) {
            handedAcquire = surface;
            acquiringAhead = true;
        }

        if (thread == null) {
            running = true;
            worker = thread = Thread.ofPlatform().name("Polydium Present").daemon().priority(Thread.MAX_PRIORITY).start(PresentThread::work);
        }

        handedSubmission = submission;
        handedPresent = present;
        job = PRESENT_JOB;

        if (workerParked)
            LockSupport.unpark(thread);
    }

    public static boolean isWorker() {
        return Thread.currentThread() == worker;
    }

    public static boolean isCapturing() {
        return capturing;
    }

    public static void capture(Runnable present) {
        if (captured != null)
            throw new IllegalStateException("A present was already captured for this frame");

        captured = present;
    }

    public static int queuePresent(VkQueue queue, long semaphore, long swapchain, int imageIndex) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPresentInfoKHR presentInfo = VkPresentInfoKHR.calloc(stack).sType$Default();
            presentInfo.pWaitSemaphores(stack.longs(semaphore));
            presentInfo.swapchainCount(1);
            presentInfo.pSwapchains(stack.longs(swapchain));
            presentInfo.pImageIndices(stack.ints(imageIndex));

            VulkanHooks.beforePresent(queue, presentInfo, stack);

            long start = GpuProfileFlag.ENABLED ? GpuProfiler.presentStart() : 0L;
            int result = KHRSwapchain.vkQueuePresentKHR(queue, presentInfo);

            if (GpuProfileFlag.ENABLED)
                GpuProfiler.presentWait(start, true, handedFrame);

            VulkanHooks.afterPresent(queue, presentInfo, result, stack);

            return result;
        }
    }

    public static void drain() {
        if (Thread.currentThread() == worker)
            return;

        long acquireStart = acquiringAhead ? System.nanoTime() : 0L;

        await();

        if (acquireStart != 0L)
            FramePath.recordAcquire(System.nanoTime() - acquireStart);

        Throwable thrown = failure;

        if (thrown == null)
            return;

        failure = null;

        //? if < 26.2 {
        /*if (thrown instanceof GpuDeviceLossException) {
            Minecraft minecraft = Minecraft.getInstance();

            if (minecraft != null)
                minecraft.stop();
        }
        *///?}

        if (thrown instanceof RuntimeException runtime)
            throw runtime;

        if (thrown instanceof Error error)
            throw error;

        throw new IllegalStateException("The present thread failed", thrown);
    }

    public static void await() {
        if (Thread.currentThread() == worker)
            return;

        int spins = 0;

        while (job != null) {
            if (spins < SPINS) {
                spins++;
                Thread.onSpinWait();
                continue;
            }

            waiting = Thread.currentThread();

            if (job != null)
                LockSupport.parkNanos(PresentThread.class, 1_000_000L);

            waiting = null;
        }
    }

    public static void stop() {
        Thread thread = worker;

        if (thread == null) {
            drain();

            return;
        }

        try {
            drain();
        } finally {
            running = false;
            LockSupport.unpark(thread);

            boolean interrupted = false;

            while (thread.isAlive()) {
                try {
                    thread.join();
                } catch (InterruptedException exception) {
                    interrupted = true;
                }
            }

            worker = null;

            if (interrupted)
                Thread.currentThread().interrupt();
        }
    }

    private static void work() {
        while (running) {
            Runnable next = job;

            if (next == null) {
                workerParked = true;

                if (job == null && running)
                    LockSupport.park(PresentThread.class);

                workerParked = false;
                continue;
            }

            try {
                next.run();
            } catch (Throwable thrown) {
                failure = thrown;
            }

            job = null;

            Thread parked = waiting;

            if (parked != null)
                LockSupport.unpark(parked);
        }
    }

    private static void presentHandedOff() {
        VulkanQueue.Submission submission = handedSubmission;
        Runnable present = handedPresent;
        GpuSurface next = handedAcquire;

        handedSubmission = null;
        handedPresent = null;
        handedAcquire = null;

        VulkanHooks.presentingHandedOffFrame();
        submission.close();
        present.run();

        if (next == null || next.isSuboptimal())
            return;

        try {
            next.acquireNextTexture();
            acquiredAhead = true;
        } catch (SurfaceException exception) {
            aheadFailure = exception;
        }
    }
}
//?}
