package org.polyfrost.polydium.compat;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.nbt.CompoundTag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Essential copies servers.dat to servers.essential.dat on every server list save. Running that write on the
 * render thread freezes the game on slow disks, so it is queued here, in order, and flushed on exit. A
 * load that comes before the write is done gets the queued tag.
 */
public final class EssentialServerListBackup {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/essential");
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Polydium Essential server list backup");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicReference<CompoundTag> QUEUED = new AtomicReference<>();
    private static volatile Future<?> last = CompletableFuture.completedFuture(null);

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(EssentialServerListBackup::flush, "Polydium Essential server list flush"));
    }

    private EssentialServerListBackup() {
    }

    public static synchronized void submit(CompoundTag tag, Runnable write) {
        QUEUED.set(tag);
        last = EXECUTOR.submit(() -> {
            try {
                write.run();
            } catch (Throwable t) {
                LOGGER.error("Couldn't write the Essential server list backup", t);
            } finally {
                QUEUED.compareAndSet(tag, null);
            }
        });
    }

    public static CompoundTag pending() {
        return QUEUED.get();
    }

    private static void flush() {
        try {
            last.get();
        } catch (Exception e) {
            LOGGER.warn("Waiting for the Essential server list backup failed", e);
        }
    }
}
