//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import net.minecraft.client.gui.font.providers.UnihexProvider
import net.minecraft.resources.Identifier

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.Arrays
import java.util.concurrent.ConcurrentHashMap

object UnifontCache {
    private const val MAX_ENTRIES = 4
    private val CACHE: MutableMap<Key, Entry> = ConcurrentHashMap()

    @JvmStatic fun find(hexFile: Identifier, sizeOverrides: List<*>, digest: ByteArray): UnihexProvider? {
        val cached = CACHE[Key(hexFile, sizeOverrides)]
        return if (cached != null && Arrays.equals(cached.digest, digest)) cached.provider else null
    }

    @JvmStatic fun remember(hexFile: Identifier, sizeOverrides: List<*>, digest: ByteArray, provider: UnihexProvider) {
        val key = Key(hexFile, sizeOverrides)
        if (CACHE.size >= MAX_ENTRIES && !CACHE.containsKey(key)) {
            CACHE.clear()
        }
        CACHE.put(key, Entry(digest, provider))
    }

    @JvmStatic fun clear() {
        CACHE.clear()
    }

    @JvmStatic fun digest(contents: ByteArray): ByteArray {
        try {
            return MessageDigest.getInstance("SHA-256").digest(contents)
        } catch (e: NoSuchAlgorithmException) {
            throw IllegalStateException(e)
        }
    }

    @JvmRecord private data class Key(val hexFile: Identifier, val sizeOverrides: List<*>)

    @JvmRecord private data class Entry(val digest: ByteArray, val provider: UnihexProvider)
}
//?}
