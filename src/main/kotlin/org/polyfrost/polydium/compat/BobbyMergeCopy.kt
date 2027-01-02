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

    private fun isMarked(targetAge: Long): Boolean = targetAge < 0

    // A listed age is when the chunk was last received, which can be newer than what was saved
    @JvmStatic fun keepsSaved(saved: CompletableFuture<Optional<CompoundTag>>, source: CompoundTag, targetAge: Long): Boolean {
        val chunk = corruptAsMissing(saved).join().orElse(null) ?: return false
        val targetSavedAt = savedAt(chunk)
        val sourceSavedAt = savedAt(source)
        return targetSavedAt > sourceSavedAt || isMarked(targetAge) && targetSavedAt == sourceSavedAt
    }

    // Bobby leaves the target's entry alone for 0. A saved chunk without an entry would be lost in the next merge.
    @JvmStatic fun ageToList(age: Long, targetAge: Long, kept: Boolean): Long =
        if (targetAge < -UNKNOWN_AGE || kept && targetAge != 0L) 0 else age.coerceAtLeast(UNKNOWN_AGE)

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
