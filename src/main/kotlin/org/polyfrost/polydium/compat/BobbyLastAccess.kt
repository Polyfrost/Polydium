package org.polyfrost.polydium.compat

import java.util.concurrent.CompletableFuture
import java.util.function.Supplier
//? if >= 1.21.11 {
import net.minecraft.util.Util
//?} else
//import net.minecraft.Util
import org.polyfrost.polydium.mixin.client.compat.bobby.BobbyLastAccessInvoker
import org.slf4j.LoggerFactory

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

    fun await(): Any? {
        opened.join()
        return file
    }
}
