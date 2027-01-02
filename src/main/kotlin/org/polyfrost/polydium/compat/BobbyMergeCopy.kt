package org.polyfrost.polydium.compat

import net.minecraft.nbt.CompoundTag
import java.util.Optional
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture

object BobbyMergeCopy {
    @JvmStatic fun markIfNewer(targetAge: Long, sourceAge: Long): Long = if (targetAge > sourceAge) -targetAge else targetAge

    @JvmStatic fun isMarkedNewer(targetAge: Long): Boolean = targetAge < 0

    @JvmStatic fun isSavedAtLeastAsNew(saved: CompletableFuture<Optional<CompoundTag>>, source: CompoundTag): Boolean {
        val chunk = unreadableAsMissing(saved).join().orElse(null)
        return chunk != null && savedAt(chunk) >= savedAt(source)
    }

    @JvmStatic fun unreadableAsMissing(read: CompletableFuture<Optional<CompoundTag>>): CompletableFuture<Optional<CompoundTag>> =
        read.exceptionally { error ->
            if (error is CancellationException || error.cause is CancellationException) throw error
            Optional.empty()
        }

    private fun savedAt(chunk: CompoundTag): Long =
        //? if >= 1.21.11 {
        chunk.getLongOr("age", 0L)
        //?} else
        //chunk.getLong("age")
}
