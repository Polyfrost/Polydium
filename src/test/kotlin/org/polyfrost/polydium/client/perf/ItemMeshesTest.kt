//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.SharedConstants
import net.minecraft.client.model.geom.builders.UVPair
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.chunk.ChunkSectionLayer
import net.minecraft.client.renderer.feature.ItemFeatureRenderer
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.resources.model.geometry.BakedQuad
import net.minecraft.core.Direction
import net.minecraft.resources.Identifier
import net.minecraft.server.Bootstrap
import net.minecraft.world.item.ItemDisplayContext
import org.joml.Vector3f
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.PolydiumToggles
import java.nio.ByteOrder
import java.util.List as JavaList
import java.util.function.BooleanSupplier

class ItemMeshesTest {
    companion object {
        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
        }
    }

    private class Memory : ItemMeshStore.Memory {
        val written = HashMap<Int, IntArray>()
        var closed = 0

        override fun write(firstQuad: Int, data: IntArray) {
            written[firstQuad] = data.copyOf()
        }

        override fun close() {
            written.clear()
            closed++
        }
    }

    private class Draw : ItemMeshFrame.Draw {
        var first: ItemMeshFrame.Batch? = null

        override fun `polydium$itemBatch`() = first

        override fun `polydium$setItemBatch`(batch: ItemMeshFrame.Batch?) {
            first = batch
        }
    }

    private class Renderer : ItemMeshes.Renderer {
        val frame = ItemMeshFrame()
        val draws = LinkedHashMap<RenderType, Draw>()

        override fun `polydium$itemFrame`() = frame

        override fun `polydium$drawOf`(type: RenderType) = draws.getOrPut(type) { Draw() }
    }

    private val memory = Memory()
    private val sword = flat(100)
    private val block = JavaList.copyOf(List(6) { quad(blockMaterial()) })
    private val glass = JavaList.copyOf(List(6) { quad(material(Sheets.translucentItemSheet())) })

    private fun material(type: RenderType, tint: Int = -1, emission: Int = 0/*? if >= 26.3 {*/, glint: RenderType = if (type === Sheets.cutoutBlockItemSheet()) Sheets.cutoutBlockItemGlintSheet() else Sheets.cutoutItemGlintSheet()/*?}*/): BakedQuad.MaterialInfo {
        val constructor = BakedQuad.MaterialInfo::class.java.declaredConstructors.single()
        //? if >= 26.3 {
        return constructor.newInstance(null, ChunkSectionLayer.CUTOUT, type, glint, Sheets.cutoutItemGlintSpecialSheet(), tint, null, emission) as BakedQuad.MaterialInfo
        //?} else {
        /*val values = constructor.parameterTypes.map { if (it == Boolean::class.java) true else null }.toTypedArray<Any?>()
        fun slots(kind: Class<*>) = constructor.parameterTypes.indices.filter { constructor.parameterTypes[it] == kind }
        slots(ChunkSectionLayer::class.java).forEach { values[it] = ChunkSectionLayer.CUTOUT }
        slots(RenderType::class.java).forEach { values[it] = type }
        slots(Int::class.java).zip(listOf(tint, emission)).forEach { (slot, value) -> values[slot] = value }
        return constructor.newInstance(*values) as BakedQuad.MaterialInfo
        *///?}
    }

    private fun blockMaterial() = material(Sheets.cutoutBlockItemSheet())

    private fun quad(material: BakedQuad.MaterialInfo, direction: Direction = Direction.SOUTH) = BakedQuad(
        Vector3f(1F, 2F, 3F), Vector3f(4F, 5F, 6F), Vector3f(7F, 8F, 9F), Vector3f(10F, 11F, 12F),
        UVPair.pack(0.1F, 0.2F), UVPair.pack(0.3F, 0.4F), UVPair.pack(0.5F, 0.6F), UVPair.pack(0.7F, 0.8F), direction, material
    )

    private fun flat(quads: Int, tint: Int = -1): List<BakedQuad> = material(Sheets.cutoutItemSheet(), tint).let { m -> JavaList.copyOf(List(quads) { quad(m) }) }

    private fun part(quads: List<BakedQuad>, foil: FoilType = FoilType.NONE, context: ItemDisplayContext = ItemDisplayContext.GROUND, outline: Int = 0, pose: PoseStack = PoseStack(), tints: IntArray = IntArray(0)) =
        ItemFeatureRenderer.Submit(pose.last(), context, 0, 0, outline, tints, quads, foil)

    private fun stack(layers: Int = 1, parts: () -> List<ItemFeatureRenderer.Submit>): List<ItemFeatureRenderer.Submit> {
        ItemMeshes.beginStack(layers)
        return parts().also { ItemMeshes.endStack() }
    }

    // Enough of the usual kind for the new path to be worth it, and whatever is asked about
    private fun drawn(repeat: Int = 6, more: () -> List<ItemFeatureRenderer.Submit>): List<Boolean> {
        ItemMeshes.beginFrame()
        repeat(repeat) { stack { listOf(part(sword)) } }
        val asked = more()
        val renderer = Renderer()
        ItemMeshes.beginPrepare()
        renderer.frame.beginGroup()
        val result = asked.map { ItemMeshes.add(it, renderer) }
        renderer.frame.clear()
        renderer.frame.close()
        ItemMeshes.beginPrepare()
        return result
    }

    private fun settled(more: () -> List<ItemFeatureRenderer.Submit>): List<Boolean> {
        repeat(4) { drawn(more = more) }
        return drawn(more = more)
    }

    @BeforeEach
    fun switchOn() {
        ItemMeshes.compiler = { true }
        ItemMeshes.store = ItemMeshStore(memory)
        ItemMeshes.itemMixin = ""
        ItemMeshes.checkedEpoch = ModelInstancing.epoch
        PolydiumToggles.itemMeshes = true
    }

    @AfterEach
    fun reset() {
        ItemMeshes.closed = false
        ModelInstancing.shaderPackInUse = BooleanSupplier { false }
        PolydiumToggles.itemMeshes = true
    }

    @Test
    fun `opaque items are drawn from meshes`() {
        assertEquals(listOf(true), settled { stack { listOf(part(sword)) } })
        assertEquals(listOf(true), settled { stack { listOf(part(sword, FoilType.STANDARD)) } })
        assertEquals(listOf(true), settled { stack { listOf(part(block)) } })
        assertEquals(listOf(true, true), settled { stack(2) { listOf(part(sword), part(flat)) } })
    }

    private val flat = flat(3)

    @Test
    fun `everything else keeps the old path`() {
        assertEquals(listOf(false), settled { stack { listOf(part(glass)) } })
        assertEquals(listOf(false), settled { stack { listOf(part(sword, FoilType.SPECIAL)) } })
        assertEquals(listOf(false, false), settled { stack { listOf(part(sword), part(sword, outline = -1)) } })
        assertEquals(listOf(false), settled { stack { listOf(part(sword, context = ItemDisplayContext.GUI)) } })
        assertEquals(listOf(false), settled { stack { listOf(part(sword, context = ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) } })
        assertEquals(listOf(false), settled { listOf(part(sword)) })
        val mutable = ArrayList(sword)
        assertEquals(listOf(false), settled { stack { listOf(part(mutable)) } })
        val sheared = PoseStack().apply { last().pose().m10(0.5F) }
        assertEquals(listOf(false), settled { stack { listOf(part(sword, pose = sheared)) } })
    }

    @Test
    fun `a shader pack that starts after the frame began keeps every item`() {
        val items = { stack { listOf(part(sword)) } }
        assertEquals(listOf(true), settled(items))
        assertEquals(listOf(false), drawn {
            ModelInstancing.shaderPackInUse = BooleanSupplier { true }
            items()
        })
        ModelInstancing.shaderPackInUse = BooleanSupplier { false }
        assertEquals(listOf(true), drawn(more = items))
    }

    @Test
    fun `nothing is drawn between a resource reload and the next frame`() {
        val items = { stack { listOf(part(sword)) } }
        assertEquals(listOf(true), settled(items))
        assertEquals(listOf(false, false), drawn {
            val before = items()
            ItemMeshes.resourcesReloaded()
            before + items()
        })
        assertEquals(listOf(true), drawn(more = items))
    }

    @Test
    fun `a stack takes one path with all its layers`() {
        assertEquals(listOf(false, false), settled { stack(2) { listOf(part(sword), part(glass)) } })
        assertEquals(listOf(false, false), settled { stack(2) { listOf(part(sword), part(block)) } })
        // The other layer is a model of its own, or drawn by Fabric
        assertEquals(listOf(false), settled { stack(2) { listOf(part(sword)) } })
        val mixed = JavaList.copyOf(sword + block)
        assertEquals(listOf(false), settled { stack { listOf(part(mixed)) } })
    }

    @Test
    fun `mirrored, scaled and turned items are fine`() {
        val pose = PoseStack().apply {
            scale(-1F, 1F, 1F)
            rotateAround(Axis.YP.rotationDegrees(33F), 0F, 0F, 0F)
            scale(0.5F, 2F, 0.25F)
        }
        assertEquals(listOf(true), settled { stack { listOf(part(sword, pose = pose)) } })
    }

    @Test
    fun `a model is only uploaded once it has been seen for a few frames`() {
        repeat(ItemMeshStore.SETTLED_FRAMES - 1) { assertEquals(listOf(false), drawn { stack { listOf(part(sword)) } }) }
        assertTrue(memory.written.isEmpty())
        drawn { stack { listOf(part(sword)) } }
        assertEquals(1, memory.written.size)
        repeat(20) { drawn { stack { listOf(part(flat(1))) } } }
        assertEquals(1, memory.written.size)
    }

    @Test
    fun `a model that cannot be drawn is not uploaded`() {
        settled { stack { listOf(part(glass)) } + stack { listOf(part(flat, FoilType.SPECIAL)) } + stack { listOf(part(block, outline = -1)) } }
        assertEquals(setOf(0), memory.written.keys)
        assertEquals(sword.size, ItemMeshes.store.usedQuads())
    }

    //? if >= 26.3 {
    @Test
    fun `a model with several glint types keeps the old path`() {
        val other = material(Sheets.cutoutItemSheet(), glint = Sheets.cutoutBlockItemGlintSheet())
        val model = JavaList.copyOf(flat + quad(other))
        assertEquals("several glint types", ItemMesh.unsupported(model))
        assertEquals(listOf(false), settled { stack { listOf(part(model, FoilType.STANDARD)) } })
    }
    //?}

    @Test
    fun `few items keep the old path`() {
        repeat(5) { drawn(0) { stack { listOf(part(sword)) } } }
        assertEquals(listOf(false), drawn(0) { stack { listOf(part(sword)) } })
        assertEquals(listOf(true), drawn(6) { stack { listOf(part(sword)) } })
    }

    @Test
    fun `the switch, a reload and closing`() {
        assertEquals(listOf(true), settled { stack { listOf(part(sword)) } })
        PolydiumToggles.itemMeshes = false
        assertEquals(listOf(false), drawn { stack { listOf(part(sword)) } })
        PolydiumToggles.itemMeshes = true
        assertEquals(listOf(true), drawn { stack { listOf(part(sword)) } })
        ItemMeshes.close()
        assertTrue(memory.written.isEmpty())
        assertEquals(0, ItemMeshes.store.modelCount())
        assertEquals(listOf(false), settled { stack { listOf(part(sword)) } })
        assertTrue(memory.written.isEmpty())
    }

    @Test
    fun `packs a quad`() {
        val mesh = ItemMesh()
        mesh.bake(listOf(quad(material(Sheets.cutoutItemSheet(), 2, 9), Direction.DOWN), quad(material(Sheets.cutoutItemSheet()))))
        val data = mesh.data
        assertEquals(2 * ItemMesh.QUAD_INTS, data.size)
        assertEquals((1..12).map { it.toFloat() }, (0 until 4).flatMap { c -> (0 until 3).map { Float.fromBits(data[c * 4 + it]) } })
        assertEquals(listOf(0.1F, 0.2F, 0.3F, 0.4F, 0.5F, 0.6F, 0.7F, 0.8F), (16 until 24).map { Float.fromBits(data[it]) })
        assertEquals(-127, (data[3] shl 16) shr 24)
        assertEquals(2, data[3] ushr 24 and 7)
        assertEquals(9, data[3] ushr 27)
        assertEquals(4, data[ItemMesh.QUAD_INTS + 3] ushr 24)
        assertEquals("more than 4 tints", ItemMesh.unsupported(flat(1, 4)))
        assertNull(ItemMesh.unsupported(flat(1, 3)))
        assertEquals("empty model", ItemMesh.unsupported(emptyList()))
    }

    @Test
    fun `packs records, in chunks, one batch per type and group`() {
        val frame = ItemMeshFrame()
        val type = Sheets.cutoutItemSheet()
        val mesh = ItemMesh().apply { bake(flat(35)); firstQuad = 1000 }
        val small = ItemMesh().apply { bake(flat(2)); firstQuad = 7 }
        val pose = PoseStack().apply { translate(5F, 6F, 7F); scale(2F, 3F, 4F) }.last().pose()
        frame.beginGroup()
        val draw = Draw()
        assertNull(frame.find(type))
        val batch = frame.start(type, null, draw)
        assertSame(batch, frame.find(type))
        assertSame(batch, draw.first)
        batch.add(small, pose, 0x00F00050, 0x000A0003, intArrayOf(0x11223344))
        assertEquals(2, batch.mostQuads)
        batch.add(mesh, pose, 1, 2, IntArray(0))
        frame.beginGroup()
        assertNull(frame.find(type))
        val other = frame.start(type, null, Draw())
        repeat(1000) { other.add(small, pose, it, 0, IntArray(0)) }
        val bytes = frame.pack().order(ByteOrder.nativeOrder())
        assertEquals((4 + 1000) * ItemMeshFrame.RECORD_BYTES, bytes.remaining())
        assertEquals(4 * ItemMeshFrame.RECORD_BYTES, other.firstByte)
        assertEquals(listOf(2F, 0F, 0F, 5F, 0F, 3F, 0F, 6F, 0F, 0F, 4F, 7F), (0 until 12).map { bytes.getFloat(it * 4) })
        assertEquals(listOf(0x22, 0x33, 0x44, 0x11), (48 until 52).map { bytes.get(it).toInt() })
        assertEquals(-1, bytes.getInt(52))
        assertEquals(listOf<Short>(3, 10, 0x50, 0xF0), (0 until 4).map { bytes.getShort(64 + it * 2) })
        assertEquals(listOf(7 to 2, 1000 to 16, 1016 to 16, 1032 to 3), (0 until 4).map { bytes.getInt(it * 80 + 72) to bytes.getInt(it * 80 + 76) })
        assertEquals(16, batch.mostQuads)
        assertEquals(999, bytes.getInt(1003 * 80 + 68))
        frame.clear()
        assertTrue(frame.isEmpty)
        frame.close()
    }

    @Test
    fun `the store is bounded and drops what is no longer seen`() {
        val store = ItemMeshStore(memory)
        val models = List(ItemMeshStore.MAX_QUADS / 1000 + 1) { flat(1000) }
        for (frame in 1L..5L) models.forEach { store.get(it, frame) }
        val refused = models.filter { store.get(it, 5L).reason != null }
        assertEquals(1, refused.size)
        assertEquals("no room for its mesh", store.get(refused.single(), 5L).reason)
        val kept = models.first()
        for (frame in 6L..1300L) {
            store.sweep(frame)
            store.get(kept, frame)
            if (frame > 700) store.get(refused.single(), frame)
        }
        assertEquals(2, store.modelCount())
        assertEquals(2000, store.usedQuads())
        assertEquals(setOf(0, 1000), memory.written.keys)
        assertNull(store.get(refused.single(), 1300L).reason)
        repeat(ItemMeshStore.MAX_MODELS * 2) { store.get(flat(1), 1301L + it / 1000) }
        assertTrue(store.modelCount() <= ItemMeshStore.MAX_MODELS)
        store.clear()
        assertEquals(0, store.usedQuads())
    }

    @Test
    fun `meshes neither age nor move while the switch is off`() {
        val other = { stack { listOf(part(block)) } }
        assertEquals(listOf(true), settled(other))
        val written = memory.written.keys.toSet()
        PolydiumToggles.itemMeshes = false
        repeat(ItemMeshStore.UNUSED_FRAMES + 2 * ItemMeshStore.SWEEP_FRAMES) { ItemMeshes.beginFrame() }
        assertEquals(0, memory.closed)
        PolydiumToggles.itemMeshes = true
        assertEquals(listOf(true), drawn(more = other))
        assertEquals(0, memory.closed)
        assertEquals(written, memory.written.keys)
    }

    @Test
    fun `only the opaque item types are supported`() {
        val texture = Identifier.withDefaultNamespace("textures/entity/test.png")
        val types = RenderTypes::class.java.methods.filter { it.returnType == RenderType::class.java && it.parameterTypes.contentEquals(arrayOf(Identifier::class.java)) }
            .associate { it.name to it.invoke(null, texture) as RenderType }
        val supported = types.filterValues { !it.sortOnUpload() && ItemMeshPipelines.supports(InstancedPipelines.pipelineOf(it)) }.keys
        assertEquals(setOf("itemCutout"/*? if >= 26.3 {*/, "itemCutoutGlint"/*?}*/), supported)
        assertEquals(2, itemMeshPipelines().map { it.location }.distinct().size)
    }
}

internal fun itemMeshPipelines() = listOf(
    Sheets.cutoutItemSheet(),
    //? if >= 26.3 {
    Sheets.cutoutItemGlintSheet(),
    //?} else
    //RenderTypes.glint(),
).map { ItemMeshPipelines.copy(InstancedPipelines.pipelineOf(it)) }
//?}
