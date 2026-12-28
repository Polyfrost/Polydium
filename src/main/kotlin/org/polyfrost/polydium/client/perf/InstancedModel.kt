package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.buffers.GpuBuffer
//? if >= 26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
//?} else
//import com.mojang.blaze3d.vertex.VertexFormat.Mode as PrimitiveTopology
import java.nio.ByteBuffer
import net.minecraft.client.model.geom.ModelPart
import org.joml.Math
import org.joml.Matrix4fc
import org.lwjgl.system.MemoryUtil

// One model's unposed vertices, and its parts as a flat list in drawing order. Parts with cubes own a slot, the index
// their vertices carry; writeMatrices fills one matrix per slot from the parts' current pose.
class InstancedModel private constructor(nodes: List<Node>, private val source: PartMesh?) {
    private val parts: Array<ModelPart> = Array(nodes.size) { nodes[it].part }
    private val cubes: Array<List<ModelPart.Cube>> = Array(nodes.size) { nodes[it].part.cubes }
    private val children: Array<Map<String, ModelPart>> = Array(nodes.size) { nodes[it].part.children }
    private val cubeCounts = IntArray(nodes.size) { this.cubes[it].size }

    // Drawn in place of the part's cubes
    private val meshes: Array<Any?> = Array(nodes.size) { nodes[it].mesh }
    private val polygons: Array<FloatArray?> = Array(nodes.size) { nodes[it].polygons }
    private val childCounts = IntArray(nodes.size) { this.children[it].size }
    private val parents = IntArray(nodes.size) { nodes[it].parent * FLOATS }

    // Index after the part's last descendant
    private val ends = IntArray(nodes.size) { nodes[it].end }

    // First slot at or after the part; the part owns it if it has cubes
    private val slots = this.cubeCounts.runningFold(0) { slot, count -> if (count > 0) slot + 1 else slot }.toIntArray()
    private val world = FloatArray(nodes.size * FLOATS)
    private val slotCount = this.slots.last()
    private val vertexCount = nodes.sumOf { node ->
        node.polygons?.let { it.size / SkinLayerMeshes.QUAD_FLOATS * 4 } ?: node.part.cubes.sumOf { it.polygons.size * 4 }
    }

    @JvmField internal var vertexBuffer: GpuBuffer? = null

    @JvmField internal var lastSeen = 0L

    private class Node(@JvmField val part: ModelPart, @JvmField val parent: Int) {
        @JvmField var mesh: Any? = null

        @JvmField var polygons: FloatArray? = null

        @JvmField var end = 0
    }

    fun slotCount(): Int = this.slotCount

    fun vertexCount(): Int = this.vertexCount

    fun indexCount(): Int = this.vertexCount / 4 * 6

    // False once another mod has added or removed cubes or children
    val isCurrent: Boolean get() {
        for (i in this.parts.indices) {
            if (this.cubes[i].size != this.cubeCounts[i] || this.children[i].size != this.childCounts[i]) {
                return false
            }
        }
        return true
    }

    // Whether these are the parts of that model, with the meshes they hold now
    internal fun matches(base: InstancedModel, mesh: (ModelPart) -> Any?): Boolean {
        if (this.parts.size != base.parts.size) {
            return false
        }
        for (i in this.parts.indices) {
            if (this.parts[i] !== base.parts[i] || this.meshes[i] !== mesh(this.parts[i])) {
                return false
            }
        }
        return true
    }

    internal fun firstMesh(mesh: (ModelPart) -> Any?): Any? = this.parts.firstNotNullOfOrNull(mesh)

    // The same parts with those meshes, or null if one of them has to draw itself
    internal fun withMeshes(source: PartMesh, mesh: (ModelPart) -> Any?): InstancedModel? {
        val nodes = ArrayList<Node>()
        collect(this.parts[0], 0, nodes)
        for (node in nodes) {
            val held = mesh(node.part) ?: continue
            // Without cubes the part has no slot
            if (node.part.cubes.isEmpty() || node.part.children.isNotEmpty()) {
                return null
            }
            node.mesh = held
            node.polygons = source.polygons(held) ?: return null
        }
        return InstancedModel(nodes, source)
    }

    fun writeVertices(out: ByteBuffer) {
        for (i in this.parts.indices) {
            val quads = this.polygons[i]
            if (quads != null) {
                writeMesh(out, quads, this.slots[i])
                continue
            }
            for (cube in this.cubes[i]) {
                for (polygon in cube.polygons) {
                    for (vertex in polygon.vertices()) {
                        out.putFloat(vertex.worldX()).putFloat(vertex.worldY()).putFloat(vertex.worldZ())
                        out.putFloat(vertex.u()).putFloat(vertex.v())
                        out.put(snorm(polygon.normal().x())).put(snorm(polygon.normal().y())).put(snorm(polygon.normal().z())).put(0.toByte())
                        out.putInt(this.slots[i])
                    }
                }
            }
        }
    }

    // Same transforms as ModelPart.render: an invisible part hides its children too, skipDraw only its own cubes. A hidden
    // slot gets a zero matrix, which collapses its faces to a point.
    @Suppress("LongMethod") // one loop over twelve locals, which every split would pass around as arguments
    fun writeMatrices(pose: Matrix4fc, address: Long) {
        val w = this.world
        var i = 0
        while (i < this.parts.size) {
            val part = this.parts[i]
            if (!part.visible) {
                val end = this.ends[i]
                MemoryUtil.memSet(address + this.slots[i].toLong() * MATRIX_BYTES, 0, (this.slots[end] - this.slots[i]).toLong() * MATRIX_BYTES)
                i = end
                continue
            }

            var p00: Float
            var p01: Float
            var p02: Float
            var p10: Float
            var p11: Float
            var p12: Float
            var p20: Float
            var p21: Float
            var p22: Float
            var p30: Float
            var p31: Float
            var p32: Float
            if (i == 0) {
                p00 = pose.m00()
                p01 = pose.m01()
                p02 = pose.m02()
                p10 = pose.m10()
                p11 = pose.m11()
                p12 = pose.m12()
                p20 = pose.m20()
                p21 = pose.m21()
                p22 = pose.m22()
                p30 = pose.m30()
                p31 = pose.m31()
                p32 = pose.m32()
            } else {
                val from = this.parents[i]
                p00 = w[from]
                p01 = w[from + 1]
                p02 = w[from + 2]
                p10 = w[from + 3]
                p11 = w[from + 4]
                p12 = w[from + 5]
                p20 = w[from + 6]
                p21 = w[from + 7]
                p22 = w[from + 8]
                p30 = w[from + 9]
                p31 = w[from + 10]
                p32 = w[from + 11]
            }

            val x = part.x * UNIT
            val y = part.y * UNIT
            val z = part.z * UNIT
            p30 += p00 * x + p10 * y + p20 * z
            p31 += p01 * x + p11 * y + p21 * z
            p32 += p02 * x + p12 * y + p22 * z

            if (part.xRot != 0.0F || part.yRot != 0.0F || part.zRot != 0.0F) {
                // By way of the same quaternion as vanilla: cosFromSin is imprecise near right angles, and
                // other formulas are off by a third of a millimetre there
                val halfX = part.xRot * 0.5F
                val halfY = part.yRot * 0.5F
                val halfZ = part.zRot * 0.5F
                val sinX = Math.sin(halfX)
                val cosX = Math.cosFromSin(sinX, halfX)
                val sinY = Math.sin(halfY)
                val cosY = Math.cosFromSin(sinY, halfY)
                val sinZ = Math.sin(halfZ)
                val cosZ = Math.cosFromSin(sinZ, halfZ)
                val cc = cosY * cosZ
                val ss = sinY * sinZ
                val sc = sinY * cosZ
                val cs = cosY * sinZ
                val qw = cosX * cc + sinX * ss
                val qx = sinX * cc - cosX * ss
                val qy = cosX * sc + sinX * cs
                val qz = cosX * cs - sinX * sc
                val ww = qw * qw
                val xx = qx * qx
                val yy = qy * qy
                val zz = qz * qz
                val xy = qx * qy
                val xz = qx * qz
                val yz = qy * qz
                val xw = qx * qw
                val yw = qy * qw
                val zw = qz * qw
                val r00 = ww + xx - zz - yy
                val r01 = 2.0F * (xy + zw)
                val r02 = 2.0F * (xz - yw)
                val r10 = 2.0F * (xy - zw)
                val r11 = yy - zz + ww - xx
                val r12 = 2.0F * (yz + xw)
                val r20 = 2.0F * (xz + yw)
                val r21 = 2.0F * (yz - xw)
                val r22 = zz - yy - xx + ww
                val q00 = p00 * r00 + p10 * r01 + p20 * r02
                val q01 = p01 * r00 + p11 * r01 + p21 * r02
                val q02 = p02 * r00 + p12 * r01 + p22 * r02
                val q10 = p00 * r10 + p10 * r11 + p20 * r12
                val q11 = p01 * r10 + p11 * r11 + p21 * r12
                val q12 = p02 * r10 + p12 * r11 + p22 * r12
                val q20 = p00 * r20 + p10 * r21 + p20 * r22
                val q21 = p01 * r20 + p11 * r21 + p21 * r22
                val q22 = p02 * r20 + p12 * r21 + p22 * r22
                p00 = q00
                p01 = q01
                p02 = q02
                p10 = q10
                p11 = q11
                p12 = q12
                p20 = q20
                p21 = q21
                p22 = q22
            }

            if (part.xScale != 1.0F || part.yScale != 1.0F || part.zScale != 1.0F) {
                p00 *= part.xScale
                p01 *= part.xScale
                p02 *= part.xScale
                p10 *= part.yScale
                p11 *= part.yScale
                p12 *= part.yScale
                p20 *= part.zScale
                p21 *= part.zScale
                p22 *= part.zScale
            }

            if (this.childCounts[i] > 0) {
                val to = i * FLOATS
                w[to] = p00
                w[to + 1] = p01
                w[to + 2] = p02
                w[to + 3] = p10
                w[to + 4] = p11
                w[to + 5] = p12
                w[to + 6] = p20
                w[to + 7] = p21
                w[to + 8] = p22
                w[to + 9] = p30
                w[to + 10] = p31
                w[to + 11] = p32
            }

            if (this.cubeCounts[i] > 0) {
                val out = address + this.slots[i].toLong() * MATRIX_BYTES
                val mesh = this.meshes[i]
                if (mesh != null) {
                    // skipDraw is about the cubes
                    val local = checkNotNull(this.source).transform(part, mesh)
                    if (local == null) {
                        MemoryUtil.memSet(out, 0, MATRIX_BYTES.toLong())
                    } else {
                        putRow(out, p00, p10, p20, p30, local)
                        putRow(out + 16L, p01, p11, p21, p31, local)
                        putRow(out + 32L, p02, p12, p22, p32, local)
                    }
                } else if (part.skipDraw) {
                    MemoryUtil.memSet(out, 0, MATRIX_BYTES.toLong())
                } else {
                    MemoryUtil.memPutFloat(out, p00)
                    MemoryUtil.memPutFloat(out + 4L, p10)
                    MemoryUtil.memPutFloat(out + 8L, p20)
                    MemoryUtil.memPutFloat(out + 12L, p30)
                    MemoryUtil.memPutFloat(out + 16L, p01)
                    MemoryUtil.memPutFloat(out + 20L, p11)
                    MemoryUtil.memPutFloat(out + 24L, p21)
                    MemoryUtil.memPutFloat(out + 28L, p31)
                    MemoryUtil.memPutFloat(out + 32L, p02)
                    MemoryUtil.memPutFloat(out + 36L, p12)
                    MemoryUtil.memPutFloat(out + 40L, p22)
                    MemoryUtil.memPutFloat(out + 44L, p32)
                }
            }
            i++
        }
    }

    fun vertexBuffer(): GpuBuffer? = this.vertexBuffer

    // Outside render passes only
    internal fun upload() {
        val data = MemoryUtil.memAlloc(this.vertexCount * VERTEX_BYTES)
        try {
            this.writeVertices(data)
            data.flip()
            this.vertexBuffer = RenderSystem.getDevice().createBuffer({ "Polydium model mesh" }, GpuBuffer.USAGE_VERTEX, data)
        } finally {
            MemoryUtil.memFree(data)
        }
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(this.indexCount())
    }

    internal fun close() {
        this.vertexBuffer?.close()
        this.vertexBuffer = null
    }

    companion object {
        const val VERTEX_BYTES = 28

        // Three rows of four floats
        const val MATRIX_BYTES = 48

        private const val UNIT = 0.0625F
        private const val FLOATS = 12

        // Why this model must be drawn the old way, or null
        fun unsupported(root: ModelPart): String? {
            // Exact classes only: Entity Model Features' own parts and cubes draw themselves differently
            if (root.javaClass != ModelPart::class.java) {
                return "custom model part"
            }
            for (cube in root.cubes) {
                if (cube.javaClass != ModelPart.Cube::class.java) {
                    return "custom model cube"
                }
                for (polygon: ModelPart.Polygon? in cube.polygons) {
                    if (polygon == null || polygon.vertices().size != 4) {
                        return "custom model cube"
                    }
                }
            }
            for (child in root.children.values) {
                val reason = unsupported(child)
                if (reason != null) {
                    return reason
                }
            }
            return null
        }

        fun of(root: ModelPart): InstancedModel {
            val nodes = ArrayList<Node>()
            collect(root, 0, nodes)
            return InstancedModel(nodes, null)
        }

        // One row of the part's matrix times the mesh's own
        private fun putRow(out: Long, x: Float, y: Float, z: Float, w: Float, local: Matrix4fc) {
            MemoryUtil.memPutFloat(out, x * local.m00() + y * local.m01() + z * local.m02())
            MemoryUtil.memPutFloat(out + 4L, x * local.m10() + y * local.m11() + z * local.m12())
            MemoryUtil.memPutFloat(out + 8L, x * local.m20() + y * local.m21() + z * local.m22())
            MemoryUtil.memPutFloat(out + 12L, x * local.m30() + y * local.m31() + z * local.m32() + w)
        }

        private fun writeMesh(out: ByteBuffer, quads: FloatArray, slot: Int) {
            for (quad in quads.indices step SkinLayerMeshes.QUAD_FLOATS) {
                for (vertex in quad + 3 until quad + SkinLayerMeshes.QUAD_FLOATS step 5) {
                    for (i in vertex until vertex + 5) {
                        out.putFloat(quads[i])
                    }
                    out.put(snorm(quads[quad])).put(snorm(quads[quad + 1])).put(snorm(quads[quad + 2])).put(0.toByte())
                    out.putInt(slot)
                }
            }
        }

        private fun collect(part: ModelPart, parent: Int, nodes: MutableList<Node>) {
            val index = nodes.size
            val node = Node(part, parent)
            nodes.add(node)
            for (child in part.children.values) {
                collect(child, index, nodes)
            }
            node.end = nodes.size
        }

        private fun snorm(value: Float): Byte = (Math.clamp(-1.0F, 1.0F, value) * 127.0F).toInt().toByte()
    }
}
//?}
