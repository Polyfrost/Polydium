package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.SpirvUnwrittenInputs
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SpirvUnwrittenInputsTest {
    private val unwritten = setOf("lightMapColor", "overlayColor", "flags", "arr")

    @Test
    fun `turns unwritten inputs into zero-initialised private variables`() {
        val slots = mutableMapOf<String, Int>()
        val rewrite = SpirvUnwrittenInputs.zeroFill(load("unwritten-inputs")) { name, _, count ->
            slots[name!!] = count
            name in unwritten
        }
        assertNotNull(rewrite)
        assertEquals(listOf("lightMapColor", "overlayColor", "flags", "arr"), rewrite!!.names())
        assertEquals(3, slots["arr"])

        val module = Module(rewrite.words())
        for (name in unwritten) {
            val id = module.names.getValue(name)
            assertEquals(PRIVATE, module.storage[id], name)
            assertEquals(5, module.variableWords[id], "$name has an initializer")
            assertNull(module.locations[id], "$name keeps no Location")
        }
        assertEquals(INPUT, module.storage[module.names.getValue("vertexColor")])
        assertEquals(INPUT, module.storage[module.names.getValue("fogDist")])
        assertEquals(setOf("vertexColor", "fogDist", "fragColor"), module.interfaceNames())
    }

    @Test
    fun `keeps zero-filled inputs in the interface from SPIR-V 1_4`() {
        val rewrite = SpirvUnwrittenInputs.zeroFill(load("unwritten-inputs-spv15")) { name, _, _ -> name in unwritten }
        assertNotNull(rewrite)
        val module = Module(rewrite!!.words())
        for (name in unwritten) {
            assertEquals(PRIVATE, module.storage[module.names.getValue(name)], name)
        }
        assertEquals(unwritten + setOf("vertexColor", "fogDist", "fragColor"), module.interfaceNames())
    }

    @Test
    fun `leaves modules with nothing unwritten alone`() {
        assertNull(SpirvUnwrittenInputs.zeroFill(load("unwritten-inputs")) { _, _, _ -> false })
    }

    @Test
    fun `gives up on inputs that need to stay inputs`() {
        assertNull(SpirvUnwrittenInputs.zeroFill(load("interpolate-at-centroid")) { name, _, _ -> name == "overlayColor" })
    }

    private fun load(name: String): IntArray {
        val bytes = javaClass.getResourceAsStream("/spirv/$name.frag.spv")!!.use { it.readBytes() }
        val ints = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer()
        return IntArray(ints.remaining()).also { ints.get(it) }
    }

    private class Module(words: IntArray) {
        val names = mutableMapOf<String, Int>()
        val storage = mutableMapOf<Int, Int>()
        val variableWords = mutableMapOf<Int, Int>()
        val locations = mutableMapOf<Int, Int>()
        var entryInterface = listOf<Int>()

        init {
            var i = 5
            while (i < words.size) {
                val count = words[i] ushr 16
                when (words[i] and 0xFFFF) {
                    5 -> names[string(words, i + 2)] = words[i + 1]
                    15 -> {
                        var end = i + 3
                        while (words[end] ushr 24 != 0) end++
                        entryInterface = words.slice(end + 1 until i + count)
                    }
                    59 -> {
                        storage[words[i + 2]] = words[i + 3]
                        variableWords[words[i + 2]] = count
                    }
                    71 -> if (words[i + 2] == 30) locations[words[i + 1]] = words[i + 3]
                }
                i += count
            }
        }

        fun interfaceNames(): Set<String> = entryInterface.map { id -> names.entries.first { it.value == id }.key }.toSet()

        private fun string(words: IntArray, start: Int): String = buildString {
            var w = start
            while (true) {
                for (b in 0 until 4) {
                    val c = (words[w] ushr (b * 8)) and 0xFF
                    if (c == 0) return@buildString
                    append(c.toChar())
                }
                w++
            }
        }
    }

    private companion object {
        const val INPUT = 1
        const val PRIVATE = 6
    }
}
