package org.polyfrost.polydium.compat

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Properties

object IndigoConfigBackup {
    /**
     * Copies the malformed config aside and clears what was partly loaded. Indigo catches the returned
     * IOException, keeps its defaults and then overwrites the file, so this rethrows the original error
     * when no copy could be made.
     */
    @JvmStatic fun recover(properties: Properties, file: Path, error: IllegalArgumentException): IOException {
        val copy = try {
            copyAside(file)
        } catch (failure: IOException) {
            error.addSuppressed(failure)
            throw error
        }

        properties.clear()
        return IOException("Malformed Indigo config, using defaults. The broken file was copied to $copy", error)
    }

    fun copyAside(file: Path): Path {
        val copy = Files.createTempFile(file.toAbsolutePath().parent, "${file.fileName}.", ".malformed")

        try {
            return Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            Files.deleteIfExists(copy)
            throw e
        }
    }
}
