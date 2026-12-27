package org.polyfrost.polydium.compat

//? if >= 1.21.11 && < 26.1 {
/*import java.util.concurrent.CompletableFuture
import java.util.function.Supplier
import net.minecraft.util.Util
import org.polyfrost.polydium.mixin.client.compat.bobby.BobbyLastAccessInvoker
import org.slf4j.LoggerFactory

/^*
 * A Bobby chunk storage's last_access file, opened off the render thread. Bobby deletes regions this file calls old,
 * so accesses made before it is open are kept and added once it is.
 ^/
class BobbyLastAccess(open: Supplier<Any>) {
    private val early = ArrayList<IntArray>()
    private var file: BobbyLastAccessInvoker? = null

    @Volatile
    private var ready = false

    private val opened: CompletableFuture<Void> = CompletableFuture.supplyAsync(open, Util.ioPool()).handle { result, error ->
        if (error != null) LoggerFactory.getLogger("polydium/bobby").error("Failed to open Bobby's last_access file", error)
        synchronized(early) {
            file = result as BobbyLastAccessInvoker?
            for ((x, z) in early) file?.`polydium$touchRegion`(x, z)
            early.clear()
            ready = true
        }
        null
    }

    /^* The open file, or null after keeping this access for later. Never waits, so a chunk is always written right away. ^/
    fun fileOrKeep(regionX: Int, regionZ: Int): Any? {
        if (!ready) {
            synchronized(early) {
                if (!ready) {
                    early.add(intArrayOf(regionX, regionZ))
                    return null
                }
            }
        }
        return file
    }

    /^* Waits until the folder exists and the file is open. Null if it couldn't be opened. ^/
    fun await(): Any? {
        opened.join()
        return file
    }
}
*///?}
