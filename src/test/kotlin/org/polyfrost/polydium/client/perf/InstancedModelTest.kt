package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.ByteBufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.PoseStack
//? if < 26.2
//import com.mojang.blaze3d.vertex.VertexFormatElement
import com.mojang.math.Axis
//? if >= 26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
//?} else
//import com.mojang.blaze3d.vertex.VertexFormat.Mode as PrimitiveTopology
import net.minecraft.SharedConstants
import net.minecraft.client.model.geom.LayerDefinitions
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.core.Direction
import net.minecraft.server.Bootstrap
import org.joml.Matrix4f
import org.joml.Vector3f
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.EnumSet
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.random.Random

// Does on the CPU what entity_instanced.vsh does, and compares it with the vertices vanilla writes
class InstancedModelTest {
    companion object {
        private const val LIGHT = 0x00F000A0
        private const val OVERLAY = 0x000A0003
        private const val COLOR = 0xFF336699.toInt()

        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
        }
    }

    private class Vertex(val position: FloatArray, val uv: FloatArray, val normal: ByteArray)

    private val roots by lazy { LayerDefinitions.createRoots() }

    private val entity = DefaultVertexFormat./*? if >= 26.1 {*/ENTITY/*?} else {*//*NEW_ENTITY*//*?}*/

    private fun children(part: ModelPart) = part.children
    private fun cubes(part: ModelPart) = part.cubes

    private fun flatten(part: ModelPart): List<ModelPart> = listOf(part) + children(part).values.flatMap { flatten(it) }

    private fun vanilla(root: ModelPart, pose: PoseStack): List<Vertex> = ByteBufferBuilder(1 shl 16).use { bytes ->
        val builder = BufferBuilder(bytes, PrimitiveTopology.QUADS, entity)
        root.render(pose, builder, LIGHT, OVERLAY, COLOR)
        val mesh = builder.build() ?: return listOf()
        mesh.use {
            val data = it.vertexBuffer().order(ByteOrder.nativeOrder())
            val size = entity.vertexSize
            val normal = entity./*? if >= 26.2 {*/getElement("Normal")!!.offset()/*?} else {*//*getOffset(VertexFormatElement.NORMAL)*//*?}*/
            List(data.remaining() / size) { i ->
                val at = i * size
                assertEquals(COLOR, Integer.rotateRight(Integer.reverseBytes(data.getInt(at + 12)), 8))
                Vertex(FloatArray(3) { c -> data.getFloat(at + c * 4) }, FloatArray(2) { c -> data.getFloat(at + 16 + c * 4) }, ByteArray(3) { c -> data.get(at + normal + c) })
            }
        }
    }

    // Zero-area quads are what hidden parts become; vanilla leaves them out
    private fun instanced(model: InstancedModel, pose: PoseStack): List<Vertex> {
        val vertices = ByteBuffer.allocateDirect(model.vertexCount() * InstancedModel.VERTEX_BYTES).order(ByteOrder.nativeOrder())
        model.writeVertices(vertices)
        assertEquals(0, vertices.remaining())
        val matrices = MemoryUtil.memAlloc(model.slotCount() * InstancedModel.MATRIX_BYTES + 16)
        try {
            // Whatever an earlier frame left behind must not show
            MemoryUtil.memSet(matrices, 0x7F)
            model.writeMatrices(pose.last().pose(), MemoryUtil.memAddress(matrices))
            repeat(16) { assertEquals(0x7F, matrices.get(model.slotCount() * InstancedModel.MATRIX_BYTES + it).toInt()) }
            return (0 until model.vertexCount()).mapNotNull { shade(vertices, it * InstancedModel.VERTEX_BYTES, matrices) }
        } finally {
            MemoryUtil.memFree(matrices)
        }
    }

    private fun shade(vertices: ByteBuffer, at: Int, matrices: ByteBuffer): Vertex? {
        val base = vertices.getInt(at + 24) * InstancedModel.MATRIX_BYTES
        val rows = Array(3) { r -> FloatArray(4) { c -> matrices.getFloat(base + r * 16 + c * 4) } }
        if (rows.all { row -> row.all { it == 0F } }) return null
        val local = FloatArray(3) { vertices.getFloat(at + it * 4) }
        val position = FloatArray(3) { r -> rows[r][0] * local[0] + rows[r][1] * local[1] + rows[r][2] * local[2] + rows[r][3] }
        val n = FloatArray(3) { maxOf(vertices.get(at + 20 + it) / 127F, -1F) }
        val cofactors = arrayOf(cross(rows[1], rows[2]), cross(rows[2], rows[0]), cross(rows[0], rows[1]))
        val side = sign(dot(rows[0], cofactors[0]))
        val normal = FloatArray(3) { dot(cofactors[it], n) * side }
        val length = sqrt(dot(normal, normal))
        val rounded = ByteArray(3) {
            val value = if (length > 0F) normal[it] / length else 0F
            (value.coerceIn(-1F, 1F) * 127F + sign(value) * 0.0005F).toInt().toByte()
        }
        return Vertex(position, FloatArray(2) { vertices.getFloat(at + 12 + it * 4) }, rounded)
    }

    private fun cross(a: FloatArray, b: FloatArray) = floatArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])

    private fun dot(a: FloatArray, b: FloatArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]

    // Returns how many normal bytes were off by one
    private fun compare(name: String, root: ModelPart, pose: PoseStack = mobPose(), model: InstancedModel = InstancedModel.of(root)): Int {
        val expected = vanilla(root, pose)
        val actual = instanced(model, pose)
        assertEquals(expected.size, actual.size, "$name: vertices")
        var offByOne = 0
        for (i in expected.indices) {
            assertArrayEquals(expected[i].position, actual[i].position, 4e-5F, "$name: position $i")
            assertArrayEquals(expected[i].uv, actual[i].uv, "$name: uv $i")
            for (c in 0..2) {
                val off = abs(expected[i].normal[c] - actual[i].normal[c])
                assertTrue(off <= 1, "$name: normal $i was ${actual[i].normal.toList()} instead of ${expected[i].normal.toList()}")
                offByOne += off
            }
        }
        return offByOne
    }

    // As LivingEntityRenderer builds it, at a distance from the camera
    private fun mobPose(scale: Float = 0.9375F) = PoseStack().apply {
        translate(12.3F, -1.62F, -31.7F)
        rotateAround(Axis.YP.rotationDegrees(143F), 0F, 0F, 0F)
        scale(-1F, -1F, 1F)
        scale(scale, scale, scale)
        translate(0F, -1.501F, 0F)
    }

    private fun animate(root: ModelPart, random: Random) {
        for (part in flatten(root)) {
            part.xRot = random.nextFloat() * 6F - 3F
            part.yRot = if (random.nextInt(3) == 0) 0F else random.nextFloat() * 6F - 3F
            part.zRot = if (random.nextInt(3) == 0) 0F else random.nextFloat() * 6F - 3F
            part.x += random.nextFloat() * 4F - 2F
            part.y += random.nextFloat() * 4F - 2F
        }
    }

    @Test
    fun `cow, villager and their babies match vanilla`() {
        for (layer in listOf(ModelLayers.COW, ModelLayers.COW_BABY, ModelLayers.VILLAGER, ModelLayers.VILLAGER_BABY)) {
            val root = roots.getValue(layer).bakeRoot()
            compare("$layer at rest", root)
            animate(root, Random(1))
            compare("$layer moving", root)
        }
    }

    @Test
    fun `every vanilla model matches in random poses`() {
        val random = Random(2)
        var vertices = 0
        var offByOne = 0
        for ((layer, definition) in roots) {
            val root = definition.bakeRoot()
            assertNull(InstancedModel.unsupported(root), layer.toString())
            val model = InstancedModel.of(root)
            repeat(3) {
                animate(root, random)
                offByOne += compare(layer.toString(), root, mobPose(0.5F + random.nextFloat()), model)
                vertices += model.vertexCount()
            }
        }
        println("Compared $vertices vertices of ${roots.size} models: $offByOne of ${vertices * 3} normal bytes off by one")
        assertTrue(offByOne < vertices * 3 / 200, "$offByOne of ${vertices * 3} normal bytes")
    }

    @Test
    fun `scaled, stretched and mirrored parts match, normals included`() {
        val root = roots.getValue(ModelLayers.VILLAGER).bakeRoot()
        val model = InstancedModel.of(root)
        animate(root, Random(3))
        val parts = flatten(root)
        parts[1].apply { xScale = 2F; yScale = 2F; zScale = 2F }
        parts[2].apply { xScale = 0.5F; yScale = 1.5F; zScale = 3F }
        parts[3].apply { xScale = -1F; yScale = -1F; zScale = -1F }
        compare("scaled", root, model = model)
    }

    @Test
    fun `hidden parts take their children with them, skipped ones do not`() {
        val random = Random(4)
        for (layer in listOf(ModelLayers.COW, ModelLayers.VILLAGER, ModelLayers.VILLAGER_BABY)) {
            val root = roots.getValue(layer).bakeRoot()
            val model = InstancedModel.of(root)
            val parts = flatten(root)
            repeat(50) {
                for (part in parts) {
                    part.visible = random.nextInt(4) != 0
                    part.skipDraw = random.nextInt(4) == 0
                }
                compare("$layer, round $it", root, model = model)
            }
            root.visible = false
            assertEquals(0, instanced(model, mobPose()).size)
        }
    }

    @Test
    fun `slots follow drawing order and only parts with cubes own one`() {
        for ((layer, definition) in roots) {
            val root = definition.bakeRoot()
            val model = InstancedModel.of(root)
            val parts = flatten(root)
            assertEquals(parts.count { cubes(it).isNotEmpty() }, model.slotCount(), layer.toString())
            assertEquals(parts.sumOf { part -> cubes(part).sumOf { it.polygons.size * 4 } }, model.vertexCount(), layer.toString())
        }
    }

    @Test
    fun `a child or cube added later makes the mesh out of date`() {
        val children = HashMap<String, ModelPart>()
        val cubes = ArrayList(cubes(flatten(roots.getValue(ModelLayers.COW).bakeRoot()).first { cubes(it).isNotEmpty() }))
        val root = ModelPart(cubes, children)
        val model = InstancedModel.of(root)
        assertTrue(model.isCurrent)
        children["hat"] = ModelPart(listOf(), mapOf())
        assertFalse(model.isCurrent)
        children.clear()
        assertTrue(model.isCurrent)
        cubes.add(cubes[0])
        assertFalse(model.isCurrent)
    }

    @Test
    fun `cubes of other classes are refused wherever they are`() {
        val cube = object : ModelPart.Cube(0, 0, 0F, 0F, 0F, 1F, 1F, 1F, 0F, 0F, 0F, false, 64F, 64F, EnumSet.allOf(Direction::class.java)) {}
        assertEquals("custom model cube", InstancedModel.unsupported(ModelPart(listOf(), mapOf("child" to ModelPart(listOf(cube), mapOf())))))
    }

    // Two quads, at a scale and offset of their own
    private class Voxels : PartMesh {
        val quads = FloatArray(SkinLayerMeshes.QUAD_FLOATS * 2) { if (it % SkinLayerMeshes.QUAD_FLOATS == 1) 1F else if (it % SkinLayerMeshes.QUAD_FLOATS < 3) 0F else (it * 7 % 11) / 16F }
        var visible = true
        val pose = PoseStack().apply {
            scale(1.15F, 1.035F, 1.15F)
            translate(0.06F, -0.2F, 0F)
        }

        override fun polygons(mesh: Any) = quads

        override fun transform(part: ModelPart, mesh: Any) = if (visible) pose.last().pose() else null
    }

    @Test
    fun `a mesh is drawn where the part it replaces would be, even if its cubes are skipped`() {
        val root = roots.getValue(ModelLayers.PLAYER).bakeRoot()
        animate(root, Random(3))
        val hat = root.getChild("head").getChild("hat")
        val base = InstancedModel.of(root)
        val voxels = Voxels()
        val held: (ModelPart) -> Any? = { if (it === hat) voxels else null }
        val model = checkNotNull(base.withMeshes(voxels, held))
        assertEquals(base.slotCount(), model.slotCount())
        assertEquals(base.vertexCount() - 24 + 8, model.vertexCount())
        assertTrue(model.matches(base, held))
        assertFalse(model.matches(base) { null })
        assertFalse(model.matches(InstancedModel.of(roots.getValue(ModelLayers.PLAYER).bakeRoot()), held))

        val pose = mobPose()
        root.translateAndRotate(pose)
        root.getChild("head").translateAndRotate(pose)
        hat.translateAndRotate(pose)
        val matrix = Matrix4f(pose.last().pose()).mul(voxels.pose.last().pose())
        val expected = List(8) { i ->
            val at = i / 4 * SkinLayerMeshes.QUAD_FLOATS + 3 + i % 4 * 5
            matrix.transformPosition(Vector3f(voxels.quads[at], voxels.quads[at + 1], voxels.quads[at + 2]))
        }
        hat.skipDraw = true
        val drawn = instanced(model, mobPose())
        for (point in expected) {
            assertTrue(drawn.any { abs(it.position[0] - point.x) < 4e-5F && abs(it.position[1] - point.y) < 4e-5F && abs(it.position[2] - point.z) < 4e-5F }, "$point")
        }
        voxels.visible = false
        assertEquals(drawn.size - 8, instanced(model, mobPose()).size)
        voxels.visible = true
        hat.visible = false
        assertEquals(drawn.size - 8, instanced(model, mobPose()).size)
    }

    @Test
    fun `a mesh that has to draw itself, or on a part with children, is refused`() {
        val root = roots.getValue(ModelLayers.PLAYER).bakeRoot()
        val model = InstancedModel.of(root)
        val own = object : PartMesh {
            override fun polygons(mesh: Any): FloatArray? = null
            override fun transform(part: ModelPart, mesh: Any) = throw AssertionError()
        }
        val hat = root.getChild("head").getChild("hat")
        assertNull(model.withMeshes(own) { if (it === hat) own else null })
        val voxels = Voxels()
        assertNull(model.withMeshes(voxels) { if (it === root.getChild("head")) voxels else null })
    }
}
//?}
