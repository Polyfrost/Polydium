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
 * Frees Vulkan textures and direct buffers on a background thread, except in the first frames after a swapchain
 * configure.
 * <p>
 * A configure (window resize, F11, video mode change) queues the old render targets for destruction, and Polydium
 * presents a frame before its destruction queue rotates. On Intel on Windows, freeing images on the background thread
 * while the window style or size changes can deadlock inside the driver (vmaDestroyImage and SetWindowLong never
 * return). So there, every window mode change and configure drains the frees first and the next frames run in vanilla
 * order: frees inline on the render thread, then the present.
 */
public final class BackgroundDestroyer implements DestructionQueue.Destroyer<Destroyable> {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Polydium GPU destroyer");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile CompletableFuture<Void> pending = CompletableFuture.completedFuture(null);
    private static final int VANILLA_FRAMES_AFTER_CONFIGURE = 5;
    private static int vanillaFrames;
    private static Boolean vanillaOrderAfterConfigure;

    private final DestructionQueue.Destroyer<Destroyable> vanilla;
    private List<Destroyable> batch;

    public BackgroundDestroyer(DestructionQueue.Destroyer<Destroyable> vanilla) {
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
        if ((destroyable instanceof VulkanGpuBuffer.Direct || destroyable instanceof VulkanGpuTexture || destroyable instanceof VulkanGpuTextureView)) {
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
            if (vanillaFrames > 0) {
                drain();
                destroyables.forEach(this.vanilla::destroy);
                return;
            }
            DestructionQueue.Destroyer<Destroyable> vanilla = this.vanilla;
            pending = pending.thenRunAsync(() -> destroyables.forEach(vanilla::destroy), EXECUTOR);
        }
    }

    public static void drain() {
        pending.join();
    }

    /** Render thread, before a swapchain configure. */
    public static void swapchainConfiguring() {
        holdUntilSettled();
    }

    /** Render thread, before a window mode change. */
    public static void modeChanging() {
        holdUntilSettled();
    }

    private static void holdUntilSettled() {
        if (!vanillaOrderAfterConfigure())
            return;
        drain();
        vanillaFrames = VANILLA_FRAMES_AFTER_CONFIGURE;
    }

    private static boolean vanillaOrderAfterConfigure() {
        if (vanillaOrderAfterConfigure == null) {
            GpuDevice device = RenderSystem.tryGetDevice();
            if (device == null)
                return false;
            //? if >= 26.2 {
            String vendor = device.getDeviceInfo().vendorName();
            //?} else
            /*String vendor = device.getVendor();*/
            vanillaOrderAfterConfigure = Platform.get() == Platform.WINDOWS && SodiumGlIndirect.isIntel(vendor);
        }
        return vanillaOrderAfterConfigure;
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
