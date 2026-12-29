package org.polyfrost.polydium.compat

import net.minecraft.nbt.CompoundTag
import java.util.Optional
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException

object BobbyMergeCopy {
    @JvmStatic fun markIfNewer(targetAge: Long, sourceAge: Long): Long = if (targetAge > sourceAge) -targetAge else targetAge

    @JvmStatic fun isMarkedNewer(targetAge: Long): Boolean = targetAge < 0

    @JvmStatic fun isSavedAtLeastAsNew(saved: CompletableFuture<Optional<CompoundTag>>, source: CompoundTag): Boolean {
        val chunk = try {
            saved.join().orElse(null)
        } catch (e: CompletionException) {
            if (e.cause is CancellationException) throw e
            null
        }
        return chunk != null && savedAt(chunk) >= savedAt(source)
    }

    private fun savedAt(chunk: CompoundTag): Long =
        //? if >= 1.21.11 {
        chunk.getLongOr("age", 0L)
        //?} else
        //chunk.getLong("age")
}
