package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && sodium {
import net.caffeinemc.mods.sodium.client.util.iterator.ByteIterator

internal class OcclusionSectionIterator : ByteIterator {
    private val sections = ByteArray(CAPACITY)
    private var count = 0
    private var position = 0

    internal fun reset() {
        this.count = 0
        this.position = 0
    }

    internal fun add(section: Int) {
        this.sections[this.count++] = section.toByte()
    }

    internal fun isEmpty(): Boolean = this.count == 0

    override fun hasNext(): Boolean = this.position < this.count

    override fun nextByteAsInt(): Int = this.sections[this.position++].toInt() and 0xFF

    companion object {
        private const val CAPACITY = 256
    }
}
//?}
