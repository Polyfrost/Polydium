package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.polydium.compat.VoicechatSetupPrompt
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

class VoicechatSetupPromptTest {
    @TempDir
    lateinit var gameDir: Path

    @Test
    fun `only the first claim succeeds and nothing but the marker is written`() {
        val marker = gameDir.resolve("polydium").resolve("voicechat-setup-prompted")

        assertTrue(VoicechatSetupPrompt.claim(marker))
        assertFalse(VoicechatSetupPrompt.claim(marker))
        assertFalse(VoicechatSetupPrompt.claim(marker))

        assertEquals(listOf(marker.parent), gameDir.listDirectoryEntries())
        assertEquals(listOf(marker), marker.parent.listDirectoryEntries())
    }
}
