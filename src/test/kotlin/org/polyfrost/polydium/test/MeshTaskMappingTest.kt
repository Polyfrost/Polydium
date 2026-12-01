package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class MeshTaskMappingTest {
    private val noSection = UInt.MAX_VALUE

    private class Section(val base: UInt, val faceStart: UInt, val counts: IntArray, val doubleSided: Int, val relative: IntArray)

    private class Bins(val starts: UIntArray, val offsets: UIntArray, val quadCount: UInt)

    private fun bins(section: Section): Bins {
        val visible = BooleanArray(7)
        for (axis in 0 until 3) {
            visible[axis] = section.counts[axis] != 0 && section.relative[axis] <= 0
            visible[axis + 3] = section.counts[axis + 3] != 0 && section.relative[axis] >= 0
        }
        visible[6] = section.doubleSided != 0
        val counts = section.counts + section.doubleSided

        val starts = UIntArray(4) { UInt.MAX_VALUE }
        val offsets = UIntArray(4) { UInt.MAX_VALUE }
        var sum = 0u
        var off = section.faceStart + section.base
        var pset = false
        var i = 0
        for (bin in 0 until 7) {
            if (visible[bin]) {
                if (!pset) {
                    starts[i] = sum
                    offsets[i++] = off
                }
                sum += counts[bin].toUInt()
            }
            pset = visible[bin]
            off += counts[bin].toUInt()
        }
        return Bins(starts, UIntArray(4) { offsets[it] - starts[it] }, sum)
    }

    private fun offset(gii: UInt, bins: Bins): UInt {
        val retval = when {
            gii < bins.starts[1] -> bins.offsets[0]
            gii < bins.starts[2] -> bins.offsets[1]
            gii < bins.starts[3] -> bins.offsets[2]
            else -> bins.offsets[3]
        }
        return retval + gii
    }

    private fun findSection(groupEnd: UIntArray, group: UInt, taskSections: Int): Int {
        var s = 0
        var step = taskSections / 2
        while (step > 0) {
            if (groupEnd[s + step - 1] <= group) s += step
            step = step shr 1
        }
        return s
    }

    private fun expected(section: Section): List<UInt> {
        val counts = section.counts + section.doubleSided
        val result = ArrayList<UInt>()
        var off = section.base + section.faceStart
        for (bin in 0 until 7) {
            val visible = when {
                bin < 3 -> section.relative[bin] <= 0
                bin < 6 -> section.relative[bin - 3] >= 0
                else -> true
            }
            if (visible) for (q in 0 until counts[bin]) result.add(off + q.toUInt())
            off += counts[bin].toUInt()
        }
        return result
    }

    private fun drawRegion(sections: List<Section>, taskSections: Int, meshInvocations: Int, maxGroupsX: UInt, local: Boolean): Map<Pair<Int, UInt>, Int> {
        val meshQuads = (meshInvocations / 2).toUInt()
        val taskGroups = (sections.size + taskSections - 1) / taskSections
        val indices = UIntArray(256) { 0xDEADu }
        for (i in sections.indices) indices[i] = i.toUInt()
        for (i in sections.size until taskGroups * taskSections) indices[i] = noSection

        val emitted = HashMap<Pair<Int, UInt>, Int>()
        for (taskGroup in 0 until taskGroups) {
            val binData = arrayOfNulls<Bins>(taskSections)
            val ids = IntArray(taskSections)
            val groupEnd = UIntArray(taskSections)
            for (lane in 0 until taskSections) {
                val id = indices[taskGroup * taskSections + lane]
                if (id != noSection) {
                    ids[lane] = id.toInt()
                    binData[lane] = bins(sections[id.toInt()])
                    groupEnd[lane] = (binData[lane]!!.quadCount + meshQuads - 1u) / meshQuads
                }
            }
            for (lane in 1 until taskSections) groupEnd[lane] += groupEnd[lane - 1]
            val total = groupEnd[taskSections - 1]
            val gridX = minOf(total, maxGroupsX)
            val gridY = (total + maxGroupsX - 1u) / maxGroupsX

            for (y in 0u until gridY) for (x in 0u until gridX) {
                val group = x + y * gridX
                val section = findSection(groupEnd, group, taskSections)
                val firstGroup = if (section == 0) 0u else groupEnd[section - 1]
                val quadCount = if (group < total) binData[section]!!.quadCount else 0u
                val baseQuad = (group - firstGroup) * meshQuads
                val quads = if (quadCount > baseQuad) minOf(quadCount - baseQuad, meshQuads) else 0u
                var primitives = 0u
                for (lane in 0 until meshInvocations) {
                    val gii = baseQuad + (lane shr 1).toUInt()
                    val quadId = if (gii < quadCount) offset(gii, binData[section]!!) else 0u
                    val draw = gii < quadCount && quadId != UInt.MAX_VALUE
                    val qId = ((lane and 1.inv()) * 2).toUInt()
                    val commonId = qId + (lane and 1).toUInt()
                    val peerCommonId = qId + (1 - (lane and 1)).toUInt()
                    val uniqueId = commonId + 2u
                    if (draw) {
                        primitives++
                        assertTrue(maxOf(commonId, uniqueId, peerCommonId) < quads * 4u, "vertex index past vertex count")
                        val key = ids[section] to (quadId shl 1 or (lane and 1).toUInt())
                        emitted[key] = (emitted[key] ?: 0) + 1
                    }
                    if (local) assertEquals(draw, lane.toUInt() < quads * 2u, "local primitive slot $lane")
                }
                assertTrue(primitives <= meshInvocations.toUInt() && quads * 4u <= meshInvocations.toUInt() * 2u)
            }
        }
        return emitted
    }

    private fun randomSection(random: Random, base: UInt): Section {
        val shape = random.nextInt(10)
        val counts = IntArray(6) {
            when {
                shape == 0 -> 0
                shape == 1 -> random.nextInt(200, 700)
                random.nextInt(3) == 0 -> 0
                else -> random.nextInt(1, 40)
            }
        }
        val doubleSided = if (shape == 0 || random.nextBoolean()) 0 else random.nextInt(1, 30)
        return Section(base, random.nextInt(0, 5).toUInt(), counts, doubleSided, IntArray(3) { random.nextInt(-2, 3) })
    }

    @Test
    fun `every visible quad is drawn exactly once`() {
        val random = Random(11)
        val sizes = listOf(0, 1, 15, 16, 17, 31, 32, 33, 63, 64, 65, 200, 255, 256)
        var checked = 0
        for (taskSections in listOf(16, 32, 64)) for (meshInvocations in listOf(32, 64, 128)) for (local in listOf(false, true)) {
            for (round in 0 until 12) {
                val count = if (round < sizes.size) sizes[round] else random.nextInt(0, 257)
                var base = 1u
                val sections = List(count) {
                    randomSection(random, base).also { base += (it.counts.sum() + it.doubleSided + 8).toUInt() }
                }
                val maxGroupsX = if (round % 3 == 0) 7u else 65535u
                val emitted = drawRegion(sections, taskSections, meshInvocations, maxGroupsX, local)

                val want = HashMap<Pair<Int, UInt>, Int>()
                sections.forEachIndexed { id, section ->
                    for (quad in expected(section)) for (triangle in 0u..1u) want[id to (quad shl 1 or triangle)] = 1
                }
                assertEquals(want, emitted, "task $taskSections, mesh $meshInvocations, local $local, $count sections")
                checked += want.size
            }
        }
        assertTrue(checked > 100_000, "too few triangles checked: $checked")
    }
}
