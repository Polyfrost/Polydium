package org.polyfrost.polydium.compat;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Essential copies servers.dat to servers.essential.dat on every server list save. Running that write on the
 * render thread freezes the game on slow disks, so it is queued here, in order, and flushed before the list is
 * read again and on exit.
 */
public final class EssentialServerListBackup {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/essential");
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Polydium Essential server list backup");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile Future<?> last = CompletableFuture.completedFuture(null);

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(EssentialServerListBackup::flush, "Polydium Essential server list flush"));
    }

    private EssentialServerListBackup() {
    }

    public static synchronized void submit(Runnable write) {
        last = EXECUTOR.submit(() -> {
            try {
                write.run();
            } catch (Throwable t) {
                LOGGER.error("Couldn't write the Essential server list backup", t);
            }
        });
    }

    public static void flush() {
        try {
            last.get();
        } catch (Exception e) {
            LOGGER.warn("Waiting for the Essential server list backup failed", e);
        }
    }
}
