package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.polydium.compat.IndigoConfigBackup
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.io.path.writeText

class IndigoConfigBackupTest {
    @TempDir
    lateinit var configDir: Path

    private val config get() = configDir.resolve("indigo-renderer.properties")

    private fun files() =
        configDir.walk().filter { it.isRegularFile() }.associate { it.relativeTo(configDir).toString() to it.readText() }

    @Test
    fun `only the copy is added and every other file stays the same`() {
        config.writeText("ambient-occlusion-mode=vanilla\nbroken=\\uZZZZ")
        configDir.resolve("other.properties").writeText("keep=me")
        val before = files()

        IndigoConfigBackup.copyAside(config)

        assertEquals(before + ("indigo-renderer.properties.malformed" to config.readText()), files())
    }

    @Test
    fun `an earlier copy is never overwritten`() {
        config.writeText("first=\\uZZZZ")
        IndigoConfigBackup.copyAside(config)
        config.writeText("second=\\uZZZZ")
        IndigoConfigBackup.copyAside(config)

        assertEquals(
            mapOf(
                "indigo-renderer.properties" to "second=\\uZZZZ",
                "indigo-renderer.properties.malformed" to "first=\\uZZZZ",
                "indigo-renderer.properties.malformed.1" to "second=\\uZZZZ",
            ),
            files(),
        )
    }

    @Test
    fun `the same broken file is copied once`() {
        config.writeText("broken=\\uZZZZ")

        assertEquals(IndigoConfigBackup.copyAside(config), IndigoConfigBackup.copyAside(config))
        assertEquals(2, files().size)
    }

    @Test
    fun `a missing file fails and creates nothing`() {
        assertThrows(IOException::class.java) { IndigoConfigBackup.copyAside(config) }
        assertEquals(emptyMap<String, String>(), files())
    }
}
