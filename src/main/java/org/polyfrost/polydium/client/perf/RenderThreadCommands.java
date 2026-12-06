package org.polyfrost.polydium.client.perf;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class RenderThreadCommands {
    private static final Queue<Runnable> PENDING = new ConcurrentLinkedQueue<>();

    private RenderThreadCommands() {
    }

    public static boolean offRenderThread() {
        return !RenderSystem.isOnRenderThread();
    }

    public static void defer(Runnable command) {
        PENDING.add(command);
    }

    public static void defer(ByteBuffer source, ByteBufferCommand command) {
        ByteBuffer copy = MemoryUtil.memAlloc(source.remaining());
        MemoryUtil.memCopy(source, copy);

        PENDING.add(() -> {
            try {
                command.run(copy);
            } finally {
                MemoryUtil.memFree(copy);
            }
        });
    }

    public static void defer(NativeImage source, ImageCommand command) {
        NativeImage copy = new NativeImage(source.format(), source.getWidth(), source.getHeight(), false);
        copy.copyFrom(source);

        PENDING.add(() -> {
            try (copy) {
                command.run(copy);
            }
        });
    }

    public static void flush() {
        Runnable command;

        while ((command = PENDING.poll()) != null) {
            try {
                command.run();
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("polydium/vulkan").warn("Dropped a transfer issued off the render thread", e);
            }
        }
    }

    @FunctionalInterface
    public interface ByteBufferCommand {
        void run(ByteBuffer source);
    }

    @FunctionalInterface
    public interface ImageCommand {
        void run(NativeImage source);
    }
}
