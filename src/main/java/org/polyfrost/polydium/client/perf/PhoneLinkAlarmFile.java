package org.polyfrost.polydium.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Answers PhoneLink's per-tick alarms file check from the last background result, so a slow stat never blocks
 * the render thread. A new check starts each tick once the previous one has finished, so a file that appears is
 * seen a tick or two later.
 */
public final class PhoneLinkAlarmFile {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Polydium PhoneLink alarm file check");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicBoolean CHECKING = new AtomicBoolean();
    private static volatile Path path;
    private static volatile boolean exists;

    private PhoneLinkAlarmFile() {
    }

    public static Path path(Operation<Path> original) {
        Path cached = path;
        if (cached == null) {
            cached = original.call();
            path = cached;
        }
        return cached;
    }

    public static boolean exists(Path file, LinkOption[] options, Operation<Boolean> original) {
        if (CHECKING.compareAndSet(false, true)) {
            EXECUTOR.execute(() -> {
                try {
                    exists = original.call(file, options);
                } finally {
                    CHECKING.set(false);
                }
            });
        }
        return exists;
    }
}
