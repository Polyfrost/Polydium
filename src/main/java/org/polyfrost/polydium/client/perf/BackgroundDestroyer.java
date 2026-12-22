package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.Destroyable;
import com.mojang.renderpearl.backend.vulkan.DestructionQueue;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
//?} else {
/*import org.polyfrost.polydium.vulkan.Destroyable;
import org.polyfrost.polydium.vulkan.DestructionQueue;
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer;
import org.polyfrost.polydium.vulkan.VulkanGpuTexture;
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView;
*///?}
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.system.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Frees Vulkan textures and direct buffers on a background thread, except around window mode and swapchain changes on
 * Intel on Windows.
 * <p>
 * Polydium presents a frame before its destruction queue rotates, so the render targets a resize retires are freed
 * while the first presents on the new swapchain run. On Intel on Windows that vmaDestroyImage may never return, even
 * with no other driver call running, and the next window mode change then hangs too. So there, a change first finishes
 * the handed-off present and the pending frees. The next frames, one per destruction queue slot, run in vanilla order
 * until the retired render targets are gone: frees inline on the render thread, then the present.
 */
public final class BackgroundDestroyer implements DestructionQueue.Destroyer<Destroyable> {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Polydium GPU destroyer");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile CompletableFuture<Void> pending = CompletableFuture.completedFuture(null);
    private static int queueDepth;
    private static int vanillaFrames;
    private static Boolean vanillaOrderAroundChanges;

    private final DestructionQueue.Destroyer<Destroyable> vanilla;
    private List<Destroyable> batch;

    public BackgroundDestroyer(int depth, DestructionQueue.Destroyer<Destroyable> vanilla) {
        queueDepth = depth;
        this.vanilla = vanilla;
    }

    @Override
    public void begin(int count) {
        if (pending.isCompletedExceptionally()) {
            pending.join();
        }
        this.vanilla.begin(count);
    }

    @Override
    public void destroy(Destroyable destroyable) {
        if (vanillaFrames == 0 && (destroyable instanceof VulkanGpuBuffer.Direct || destroyable instanceof VulkanGpuTexture || destroyable instanceof VulkanGpuTextureView)) {
            if (this.batch == null) {
                this.batch = new ArrayList<>();
            }
            this.batch.add(destroyable);
            return;
        }
        this.vanilla.destroy(destroyable);
    }

    @Override
    public void end() {
        this.vanilla.end();
        List<Destroyable> destroyables = this.batch;
        if (destroyables != null) {
            this.batch = null;
            DestructionQueue.Destroyer<Destroyable> vanilla = this.vanilla;
            pending = pending.thenRunAsync(() -> destroyables.forEach(vanilla::destroy), EXECUTOR);
        }
    }

    public static void drain() {
        pending.join();
    }

    /** Render thread, before a window mode change, before a surface is configured, and on every minimized frame. */
    public static void windowChanging() {
        if (!vanillaOrderAroundChanges())
            return;
        PresentThread.await();
        drain();
        vanillaFrames = queueDepth;
    }

    private static boolean vanillaOrderAroundChanges() {
        if (vanillaOrderAroundChanges == null) {
            GpuDevice device = RenderSystem.tryGetDevice();
            if (device == null)
                return false;
            //? if >= 26.2 {
            String vendor = device.getDeviceInfo().vendorName();
            //?} else
            /*String vendor = device.getVendor();*/
            vanillaOrderAroundChanges = Platform.get() == Platform.WINDOWS && SodiumGlIndirect.isIntel(vendor);
        }
        return vanillaOrderAroundChanges;
    }

    /** True while the frame must free inline and present after its submit, like vanilla. */
    public static boolean isVanillaFrame() {
        return vanillaFrames > 0;
    }

    public static void frameSubmitted() {
        if (vanillaFrames > 0) {
            vanillaFrames--;
        }
    }
}
//?}
