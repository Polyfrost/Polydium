package org.polyfrost.polydium.client.perf

import it.unimi.dsi.fastutil.HashCommon
import org.joml.Vector3fc

import java.util.concurrent.ConcurrentHashMap

class VectorInterner {
    private val vectors = ConcurrentHashMap<Key, Vector3fc>()

    fun intern(v: Vector3fc): Vector3fc {
        val key = Key(v.x().toBits(), v.y().toBits(), v.z().toBits())
        var existing: Vector3fc? = vectors[key]
        if (existing != null) return existing
        existing = vectors.putIfAbsent(key, v)
        return if (existing != null) existing else v
    }

    private class Key(private val x: Int, private val y: Int, private val z: Int) {
        private val hash: Int

        init {
            val h = HashCommon.mix((x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL)) + z * 0x9E3779B97F4A7C15uL.toLong()
            this.hash = (HashCommon.mix(h) ushr 32).toInt()
        }

        override fun hashCode(): Int = hash

        override fun equals(other: Any?): Boolean = other is Key && other.x == x && other.y == y && other.z == z
    }
}
