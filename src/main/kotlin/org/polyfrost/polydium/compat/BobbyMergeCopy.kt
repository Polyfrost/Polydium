package org.polyfrost.polydium.compat

import net.minecraft.nbt.CompoundTag
import java.io.EOFException
import java.io.UncheckedIOException
import java.util.Optional
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.zip.ZipException

object BobbyMergeCopy {
    private const val UNKNOWN_AGE = 1L

    @JvmStatic fun markUnlessOlder(targetAge: Long, sourceAge: Long): Long =
        if (targetAge > sourceAge || targetAge == UNKNOWN_AGE) -targetAge else targetAge

    @JvmStatic fun isMarked(targetAge: Long): Boolean = targetAge < 0

    @JvmStatic fun isSavedAtLeastAsNew(saved: CompletableFuture<Optional<CompoundTag>>, source: CompoundTag): Boolean {
        val chunk = corruptAsMissing(saved).join().orElse(null)
        return chunk != null && savedAt(chunk) >= savedAt(source)
    }

    // Other errors can be temporary, so they must fail the job: a finished merge deletes its source
    @JvmStatic fun corruptAsMissing(read: CompletableFuture<Optional<CompoundTag>>): CompletableFuture<Optional<CompoundTag>> =
        read.exceptionally { error ->
            if (!isCorrupt(if (error is CompletionException) error.cause else error)) throw error
            Optional.empty()
        }

    private fun isCorrupt(error: Throwable?): Boolean = when (error) {
        is EOFException, is ZipException -> true
        is CancellationException, is UncheckedIOException -> false
        else -> error is RuntimeException
    }

    private fun savedAt(chunk: CompoundTag): Long =
        //? if >= 1.21.11 {
        chunk.getLongOr("age", 0L)
        //?} else
        //chunk.getLong("age")
}
