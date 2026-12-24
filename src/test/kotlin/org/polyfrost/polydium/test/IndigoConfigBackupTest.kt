package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.polydium.compat.IndigoConfigBackup
import java.io.IOException
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.inputStream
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

        val copy = IndigoConfigBackup.copyAside(config)

        assertEquals(configDir, copy.parent)
        assertTrue(copy.fileName.toString().let { it.startsWith("indigo-renderer.properties.") && it.endsWith(".malformed") })
        assertEquals(before + (copy.fileName.toString() to config.readText()), files())
    }

    @Test
    fun `an earlier copy is never overwritten`() {
        config.writeText("first=\\uZZZZ")
        val first = IndigoConfigBackup.copyAside(config)
        config.writeText("second=\\uZZZZ")
        val second = IndigoConfigBackup.copyAside(config)

        assertEquals(
            mapOf(
                "indigo-renderer.properties" to "second=\\uZZZZ",
                first.fileName.toString() to "first=\\uZZZZ",
                second.fileName.toString() to "second=\\uZZZZ",
            ),
            files(),
        )
    }

    @Test
    fun `recover clears partly loaded properties and names the copy`() {
        config.writeText("ambient-occlusion-mode=vanilla\nbroken=\\uZZZZ")
        val properties = Properties()
        val error = assertThrows(IllegalArgumentException::class.java) { config.inputStream().use(properties::load) }

        val result = IndigoConfigBackup.recover(properties, config, error)

        assertEquals(0, properties.size)
        assertSame(error, result.cause)
        assertTrue(result.message!!.endsWith(".malformed"))
    }

    @Test
    fun `recover rethrows when no copy can be made`() {
        val properties = Properties().apply { setProperty("ambient-occlusion-mode", "vanilla") }
        val error = IllegalArgumentException("Malformed \\uxxxx encoding.")

        assertSame(error, assertThrows(IllegalArgumentException::class.java) { IndigoConfigBackup.recover(properties, config, error) })
        assertEquals(1, properties.size)
        assertEquals(1, error.suppressed.size)
    }

    @Test
    fun `a missing file fails and creates nothing`() {
        assertThrows(IOException::class.java) { IndigoConfigBackup.copyAside(config) }
        assertEquals(emptyMap<String, String>(), files())
    }
}
