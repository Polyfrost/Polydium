package org.polyfrost.polydium.compat

import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path

object VoicechatSetupPrompt {
    /** Returns true for the first caller only. [marker] remembers that across restarts. */
    @JvmStatic fun claim(marker: Path): Boolean = try {
        Files.createDirectories(marker.parent)
        Files.createFile(marker)
        true
    } catch (_: FileAlreadyExistsException) {
        false
    } catch (_: IOException) {
        true
    }
}
