//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
//? if >= 26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
//?} else
//import com.mojang.blaze3d.vertex.VertexFormat.Mode as PrimitiveTopology
import net.minecraft.SharedConstants
import net.minecraft.client.model.Model
import net.minecraft.client.model.animal.cow.CowModel
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState
//? if >= 26.2 {
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
//?} else {
/*import net.minecraft.client.renderer.SubmitNodeStorage
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
*///?}
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.resources.Identifier
import net.minecraft.server.Bootstrap
import org.apache.logging.log4j.Level
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.core.LogEvent
import org.apache.logging.log4j.core.Logger
import org.apache.logging.log4j.core.appender.AbstractAppender
import org.apache.logging.log4j.core.config.Property
import org.joml.Matrix3f
import org.joml.Matrix4f
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.PolydiumToggles
import java.nio.ByteOrder
import java.util.function.BooleanSupplier
import java.util.function.LongSupplier

// Every vanilla render type made from just a texture
internal fun texturedTypes(): Map<String, RenderType> = RenderTypes::class.java.methods
    .filter { it.returnType == RenderType::class.java && it.parameterTypes.contentEquals(arrayOf(Identifier::class.java)) }
    .associate { it.name to it.invoke(null, Identifier.withDefaultNamespace("textures/entity/test.png")) as RenderType }

internal fun supportedPipelines() = texturedTypes().values.mapNotNull { InstancedPipelines.pipelineOf(it) }.filter { InstancedPipelines.supports(it) }.distinct()

class ModelInstancingTest {
    companion object {
        private val TEXTURE = Identifier.withDefaultNamespace("textures/entity/test.png")

        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
        }
    }

    private val cow = cow()
    private val solid = RenderTypes.entityCutout(TEXTURE)
    private val armor = RenderTypes.armorCutoutNoCull(TEXTURE)
    private val eyes = RenderTypes.eyes(TEXTURE)
    private val uploads = ArrayList<InstancedModel>()

    private fun upload(model: InstancedModel) {
        uploads.add(model)
        model.vertexBuffer = MeshBuffer()
    }

    private fun cow() = CowModel(CowModel.createBodyLayer().bakeRoot())

    @BeforeEach
    fun switchOn() {
        ModelInstancing.compiler = { true }
        ModelInstancing.uploader = { upload(it) }
        ModelInstancing.modelMixin = ""
        ModelInstancing.checkedEpoch = ModelInstancing.epoch
        PolydiumToggles.modelInstancing = true
        repeat(5) { frame { crowd() } }
    }

    @AfterEach
    fun reset() {
        ModelInstancing.closed = false
        ModelInstancing.shaderPackInUse = BooleanSupplier { false }
        PolydiumToggles.modelInstancing = true
        ModelInstancing.beginFrame()
        ModelInstancing.beginPrepare()
        ModelInstancing.endPrepare()
    }

    private fun submit(type: RenderType, model: Model<*> = cow, pose: PoseStack = PoseStack(), decal: PoseStack.Pose? = null): ModelInstancingLayer {
        @Suppress("UNCHECKED_CAST") // the state is never read
        //? if >= 26.2 {
        val submit = ModelFeatureRenderer.Submit(type, pose.last(), model as Model<Any>, Any(), 0, 0, -1, null, decal)
        //?} else {
        /*val submit = SubmitNodeStorage.ModelSubmit(pose.last(), model as Model<Any>, Any(), 0, 0, -1, null, 0, decal?.let { ModelFeatureRenderer.CrumblingOverlay(0, it) })
        ModelInstancing.submitted(submit, type, submit as Any as ModelInstancingLayer)
        *///?}
        return submit as Any as ModelInstancingLayer
    }

    private fun entity(state: EntityRenderState, submits: () -> List<ModelInstancingLayer>): List<ModelInstancingLayer> {
        ModelInstancing.beginEntity(state)
        return submits().also { ModelInstancing.endEntity(state) }
    }

    private fun mob(vararg types: RenderType, model: Model<*> = cow) = entity(LivingEntityRenderState()) { types.map { submit(it, model) } }

    private fun <T> frame(submits: () -> T): T {
        ModelInstancing.beginFrame()
        return submits()
    }

    private fun crowd(type: RenderType = solid) = repeat(ModelInstancing.MIN_MOBS) { mob(type) }

    // In a crowd that is itself never uploaded
    private fun settle(model: Model<*>) = repeat(4) {
        frame {
            crowd(eyes)
            mob(solid, model = model)
        }
    }

    // The answer while features are prepared, with a crowd around so that the number of mobs is no reason
    private fun drawn(submits: () -> List<ModelInstancingLayer>): List<Boolean> {
        val layers = frame {
            crowd()
            submits()
        }
        return answers(layers)
    }

    private fun answers(layers: List<ModelInstancingLayer>): List<Boolean> {
        ModelInstancing.beginPrepare()
        return layers.map { it.`polydium$isInstanced`() }.also { ModelInstancing.endPrepare() }
    }

    @Test
    fun `only the opaque entity render types qualify`() {
        //? if >= 26.1 {
        val expected = setOf("armorCutoutNoCull", "entitySolid", "entitySolidZOffsetForward", "entityCutout", "entityCutoutCull", "entityCutoutZOffset", "endCrystalBeam")
        //?} else
        //val expected = setOf("armorCutoutNoCull", "entitySolid", "entitySolidZOffsetForward", "entityCutout", "entityCutoutNoCull", "entityCutoutNoCullZOffset", "entitySmoothCutout")
        assertEquals(expected, texturedTypes().filterValues { ModelInstancing.reason(it) == null }.keys)
    }

    @Test
    fun `copied pipelines keep the state of the original`() {
        val supported = supportedPipelines()
        assertTrue(supported.size >= 4)
        for (pipeline in supported) {
            val copy = InstancedPipelines.instanced(pipeline)
            assertSame(copy, InstancedPipelines.instanced(pipeline))
            assertEquals(pipeline.isCull, copy.isCull)
            //? if >= 26.1
            assertEquals(pipeline.depthStencilState, copy.depthStencilState)
            //? if >= 26.2 {
            assertEquals(pipeline.colorTargetStates.toList(), copy.colorTargetStates.toList())
            assertEquals(PrimitiveTopology.QUADS, copy.primitiveTopology)
            assertTrue(copy.bindGroupLayouts.containsAll(pipeline.bindGroupLayouts))
            assertEquals(pipeline.shaderDefines.flags(), copy.shaderDefines.flags())
            //?} else {
            /*assertEquals(PrimitiveTopology.QUADS, copy.vertexFormatMode)
            assertTrue(copy.uniforms.containsAll(pipeline.uniforms))
            assertEquals(pipeline.samplers, copy.samplers)
            assertEquals(pipeline.shaderDefines.flags(), copy.shaderDefines.flags() - "SMOOTH_LIGHTMAP")
            *///?}
            //? if = 26.1
            //assertEquals(pipeline.colorTargetState, copy.colorTargetState)
            assertEquals(pipeline.shaderDefines.values(), copy.shaderDefines.values())
        }
    }

    @Test
    fun `the shader is in the jar`() {
        val shader = InstancedPipelines.VERTEX_SHADER
        assertNotNull(InstancedPipelines::class.java.getResource("/assets/${shader.namespace}/shaders/${shader.path}.vsh"))
    }

    @Test
    fun `a mob whose every layer qualifies is instanced`() {
        assertEquals(listOf(true, true), drawn { mob(solid, armor) })
    }

    @Test
    fun `one unsupported layer keeps the whole mob, whichever comes first`() {
        assertEquals(listOf(false, false), drawn { mob(solid, eyes) })
        assertEquals(listOf(false, false), drawn { mob(eyes, solid) })
    }

    @Test
    fun `glinting armor and the skin under it do not affect each other`() {
        val armor = cow()
        settle(armor)
        fun player(skin: RenderType, vararg worn: RenderType) = entity(AvatarRenderState()) { listOf(submit(skin)) + worn.map { submit(it, armor) } }
        assertEquals(listOf(true, true), drawn { player(solid, this.armor) })
        assertEquals(listOf(true, false, false), drawn { player(solid, this.armor, eyes) })
        assertEquals(listOf(false, true), drawn { player(eyes, this.armor) })
        // The same model in another texture lies on the skin
        assertEquals(listOf(false, false), drawn { entity(AvatarRenderState()) { listOf(submit(solid), submit(eyes)) } })
    }

    @Test
    fun `only skins without see-through pixels are drawn opaque`() {
        fun skin(name: String, alpha: Int): Identifier {
            val texture = Identifier.withDefaultNamespace("skins/$name")
            NativeImage(64, 64, true).use {
                it.setPixel(40, 8, alpha shl 24)
                OpaqueSkins.downloaded(texture, it)
            }
            return texture
        }
        for ((alpha, opaque) in mapOf(0 to true, 25 to true, 26 to false, 254 to false, 255 to true)) {
            val texture = skin("alpha$alpha", alpha)
            val expected = if (opaque) RenderTypes./*? if >= 26.1 {*/entityCutout(texture) /*?} else {*//*entityCutoutNoCull(texture)*//*?}*/ else RenderTypes.entityTranslucent(texture)
            assertSame(expected, OpaqueSkins.find(RenderTypes.entityTranslucent(texture), texture), "$alpha")
        }
        val texture = skin("ghost", 255)
        assertSame(RenderTypes.eyes(texture), OpaqueSkins.find(RenderTypes.eyes(texture), texture))
        assertNull(ModelInstancing.reason(OpaqueSkins.find(RenderTypes.entityTranslucent(texture), texture)))
    }

    @Test
    fun `a decal keeps the mob`() {
        assertEquals(listOf(false, false), drawn { entity(LivingEntityRenderState()) { listOf(submit(solid), submit(solid, decal = PoseStack().last())) } })
    }

    @Test
    fun `mobs do not affect each other, nor one drawn inside another`() {
        lateinit var inner: List<ModelInstancingLayer>
        val outer = frame {
            crowd()
            entity(LivingEntityRenderState()) {
                val body = submit(solid)
                inner = mob(eyes)
                listOf(body, submit(solid))
            }
        }
        assertEquals(listOf(true, true, false), answers(outer + inner))
    }

    @Test
    fun `other entities and models outside an entity are left alone`() {
        assertEquals(listOf(false, false), drawn { entity(EntityRenderState()) { listOf(submit(solid)) } + submit(solid) })
    }

    @Test
    fun `a few mobs are left alone`() {
        val layers = frame { (1 until ModelInstancing.MIN_MOBS).flatMap { mob(solid) } }
        assertTrue(answers(layers).none { it })
    }

    @Test
    fun `nothing is compiled or uploaded before there is a crowd`() {
        uploads.clear()
        ModelInstancing.resourcesReloaded()
        ModelInstancing.checkedEpoch = ModelInstancing.epoch
        ModelInstancing.compiler = { throw AssertionError("compiled for a few mobs") }
        frame { }
        repeat(5) { frame { mob(solid) } }
        assertEquals(0, uploads.size)
        ModelInstancing.compiler = { true }
        repeat(5) { frame { crowd() } }
        assertEquals(1, uploads.size)
    }

    //? if >= 26.2 {
    private class Features(private val type: RenderType) : ModelInstancingRenderer {
        val frame = InstancedFrame()
        val draw = Draw()
        override fun `polydium$instancedFrame`() = frame
        override fun `polydium$currentDraw`() = draw
        override fun `polydium$currentType`() = type
    }

    @Test
    fun `a model whose render type was swapped on use is written the old way`() {
        val submit = frame {
            crowd()
            entity(LivingEntityRenderState()) { listOf(submit(solid)) }
        }.single() as Any as ModelFeatureRenderer.Submit<*>
        ModelInstancing.beginPrepare()
        val swapped = Features(RenderTypes.entityTranslucent(TEXTURE))
        assertFalse(ModelInstancing.add(submit, swapped, PoseStack(), 0, 0, -1))
        assertTrue(swapped.frame.isEmpty)
        val kept = Features(solid)
        assertTrue(ModelInstancing.add(submit, kept, PoseStack(), 0, 0, -1))
        assertFalse(kept.frame.isEmpty)
        // Without a device there is nothing to upload to
        swapped.frame.close()
        kept.frame.close()
        ModelInstancing.endPrepare()
    }
    //?} else {
    /*@Test
    fun `a model whose render type was swapped on use is written the old way`() {
        val submit = frame {
            crowd()
            mob(solid)
        }.single() as Any as SubmitNodeStorage.ModelSubmit<*>
        ModelInstancing.beginPrepare()
        assertFalse(ModelInstancing.add(submit, RenderTypes.entityTranslucent(TEXTURE), PoseStack(), 0, 0, -1))
        ModelInstancing.endPrepare()
    }
    *///?}

    @Test
    fun `a mob that no longer fits the buffer takes the old path`() {
        val layers = frame { (0..ModelInstancing.MAX_PARTS / 6).flatMap { mob(solid) } }
        val answers = answers(layers)
        assertEquals(ModelInstancing.MAX_PARTS / 6, answers.count { it })
        assertFalse(answers.last())
    }

    @Test
    fun `submits from an earlier frame are not mistaken for new ones`() {
        val old = frame { mob(solid) }
        assertEquals(listOf(false), drawn { old })
    }

    @Test
    fun `a second prepare in the same frame starts from nothing`() {
        val first = frame {
            crowd()
            mob(solid)
        }
        assertEquals(listOf(true), answers(first))
        val preview = mob(solid)
        assertEquals(listOf(false), answers(preview))
        crowd()
        assertEquals(listOf(true), answers(mob(solid)))
    }

    @Test
    fun `the switch takes effect with the next frame`() {
        val layers = frame {
            crowd()
            val body = mob(solid)
            PolydiumToggles.modelInstancing = false
            crowd()
            body + mob(solid)
        }
        assertEquals(listOf(true, true), answers(layers))
        assertEquals(listOf(false), drawn { mob(solid) })
        PolydiumToggles.modelInstancing = true
        assertEquals(listOf(true), drawn { mob(solid) })
    }

    @Test
    fun `a shader pack that starts after the frame began keeps every mob, without compiling anything`() {
        ModelInstancing.beginFrame()
        ModelInstancing.shaderPackInUse = BooleanSupplier { true }
        ModelInstancing.compiler = { throw AssertionError("compiled with a shader pack on") }
        crowd()
        assertEquals(listOf(false), answers(mob(RenderTypes.entityCutout(Identifier.withDefaultNamespace("textures/entity/pack.png")))))
        ModelInstancing.shaderPackInUse = BooleanSupplier { false }
        ModelInstancing.compiler = { true }
        assertEquals(listOf(true), drawn { mob(solid) })
    }

    @Test
    fun `nothing is drawn or compiled between a resource reload and the next frame`() {
        val type = RenderTypes.entityCutout(Identifier.withDefaultNamespace("textures/entity/reload.png"))
        ModelInstancing.beginFrame()
        crowd()
        val before = mob(solid)
        ModelInstancing.resourcesReloaded()
        ModelInstancing.compiler = { throw AssertionError("compiled before the shaders were checked") }
        crowd()
        assertEquals(listOf(false, false), answers(before + mob(type)))
        ModelInstancing.compiler = { true }
        ModelInstancing.checkedEpoch = ModelInstancing.epoch
        repeat(3) { drawn { mob(solid) } }
        assertEquals(listOf(true), drawn { mob(solid) })
    }

    @Test
    fun `a model is uploaded once, after a few frames`() {
        uploads.clear()
        val fresh = cow()
        assertEquals(listOf(false), drawn { mob(solid, model = fresh) })
        assertEquals(listOf(false), drawn { mob(solid, model = fresh) })
        assertEquals(0, uploads.size)
        repeat(2) { assertEquals(listOf(true), drawn { mob(solid, model = fresh) }) }
        assertEquals(1, uploads.size)
    }

    @Test
    fun `a model that changes shape falls back, then gets a new mesh`() {
        val children = HashMap<String, ModelPart>()
        val body = CowModel.createBodyLayer().bakeRoot().getChild("body")
        children["body"] = body
        val model = Model.Simple(ModelPart(listOf(), children)) { solid }
        repeat(3) { drawn { mob(solid, model = model) } }
        assertEquals(listOf(true), drawn { mob(solid, model = model) })
        children["hat"] = CowModel.createBodyLayer().bakeRoot().getChild("head")
        assertEquals(listOf(false), drawn { mob(solid, model = model) })
        repeat(3) { drawn { mob(solid, model = model) } }
        assertEquals(listOf(true), drawn { mob(solid, model = model) })
    }

    @Test
    fun `poses with normals the shader could not derive are refused`() {
        val pose = PoseStack().apply {
            translate(3F, 4F, 5F)
            rotateAround(Axis.YP.rotationDegrees(33F), 0F, 0F, 0F)
            scale(-1F, -1F, 1F)
            scale(0.9F, 1.4F, 0.9F)
            rotateAround(Axis.XP.rotationDegrees(71F), 0F, 0F, 0F)
        }
        assertTrue(ModelInstancing.isPlain(pose.last().pose(), pose.last().normal()))
        // Items in inventories and end crystals do this
        assertFalse(ModelInstancing.isPlain(pose.last().pose(), Matrix3f()))
        assertFalse(ModelInstancing.isPlain(pose.last().pose(), Matrix3f(pose.last().normal()).scale(-1F)))
        assertFalse(ModelInstancing.isPlain(Matrix4f().perspective(1F, 1F, 0.1F, 10F), Matrix3f()))
        assertFalse(ModelInstancing.isPlain(Matrix4f().scale(1F, 0F, 1F), Matrix3f()))
    }

    @Test
    fun `the changes Polydium makes to models do not turn it off`() {
        assertEquals("", ModelInstancing.modelMixin())
    }

    @Test
    fun `reports once, about ten seconds after the first frame with many mobs, with the reasons`() {
        val lines = ArrayList<String>()
        val appender = object : AbstractAppender("lines", null, null, true, Property.EMPTY_ARRAY) {
            override fun append(event: LogEvent) {
                lines.add(event.message.formattedMessage)
            }
        }
        val logger = LogManager.getLogger("polydium/perf") as Logger
        appender.start()
        logger.addAppender(appender)
        val level = logger.level
        logger.level = Level.INFO
        try {
            var now = 1L
            frame { }
            ModelInstancing.clock = LongSupplier { now }
            ModelInstancing.reported = false
            ModelInstancing.reportFrames = 0
            fun count(mobs: Int, others: Int) {
                frame {
                    repeat(mobs) { mob(solid) }
                    repeat(others) { mob(solid, eyes) }
                }
                answers(listOf())
                now += 1_000_000_000L
            }
            repeat(20) { count(90, 5) }
            assertEquals(listOf<String>(), lines)
            repeat(10) { count(90, 30) }
            assertEquals(listOf<String>(), lines)
            repeat(10) { count(90, 30) }
            assertEquals(1, lines.size, lines.toString())
            assertTrue(lines[0].contains("; 30.0: translucent layer: "), lines[0])
            assertTrue(lines[0].contains(" frames: 90.0 drawn from meshes on the GPU, 30.0 the old way"), lines[0])
        } finally {
            ModelInstancing.clock = LongSupplier { System.nanoTime() }
            logger.level = level
            logger.removeAppender(appender)
        }
    }

    private class MeshBuffer : GpuBuffer/*? if < 26.3 {*//*(GpuBuffer.USAGE_VERTEX, 1L)*//*?}*/ {
        var closed = 0
        override fun size() = 1L
        override fun usage() = GpuBuffer.USAGE_VERTEX
        override fun isClosed() = closed > 0
        override fun close() {
            closed++
        }

        //? if >= 26.2
        override fun map(offset: Long, length: Long, read: Boolean, write: Boolean): GpuBufferSlice.MappedView = throw UnsupportedOperationException()
    }

    // Uploads a model of its own into a buffer that counts how often it is closed
    private fun uploaded(): Pair<CowModel, MeshBuffer> {
        val buffer = MeshBuffer()
        val model = cow()
        ModelInstancing.uploader = { it.vertexBuffer = buffer }
        settle(model)
        ModelInstancing.uploader = { upload(it) }
        assertEquals(0, buffer.closed)
        return model to buffer
    }

    @Test
    fun `closing the renderer frees meshes and staging memory once, and nothing is made again`() {
        val (model, buffer) = uploaded()
        val staging = ModelInstancing.newFrame()
        val layers = frame {
            crowd()
            mob(solid)
        }
        ModelInstancing.beginPrepare()
        repeat(2) { ModelInstancing.close() }
        assertEquals(1, buffer.closed)
        assertThrows(IllegalStateException::class.java) { staging./*? if >= 26.2 {*/matrixBytes()/*?} else {*//*packBlocks(256)*//*?}*/ }
        assertTrue(layers.none { it.`polydium$isInstanced`() })
        ModelInstancing.endPrepare()

        ModelInstancing.uploader = { throw AssertionError("uploaded after the renderer was closed") }
        ModelInstancing.resourcesReloaded()
        repeat(5) { assertEquals(listOf(false), drawn { mob(solid, model = model) }) }
        ModelInstancing.checkedEpoch = ModelInstancing.epoch
    }

    @Test
    fun `closing works after the feature switched itself off`() {
        val (_, buffer) = uploaded()
        val failed = ModelInstancing::class.java.getDeclaredField("failed").apply { isAccessible = true }
        try {
            failed.setBoolean(null, true)
            ModelInstancing.beginFrame()
            assertEquals(0, buffer.closed)
            ModelInstancing.close()
            assertEquals(1, buffer.closed)
        } finally {
            failed.setBoolean(null, false)
        }
    }

    @Test
    fun `a mesh whose upload fails halfway is closed`() {
        val failed = ModelInstancing::class.java.getDeclaredField("failed").apply { isAccessible = true }
        val buffer = MeshBuffer()
        ModelInstancing.uploader = {
            it.vertexBuffer = buffer
            error("test")
        }
        try {
            settle(cow())
            assertEquals(1, buffer.closed)
            assertTrue(failed.getBoolean(null))
        } finally {
            failed.setBoolean(null, false)
        }
    }

    @Test
    fun `meshes nobody draws are closed after a while, switched on or off`() {
        for (on in listOf(true, false)) {
            val (_, buffer) = uploaded()
            PolydiumToggles.modelInstancing = on
            repeat(4300) { ModelInstancing.beginFrame() }
            assertEquals(1, buffer.closed)
            PolydiumToggles.modelInstancing = true
        }
    }

    private class Draw : InstancedDraw {
        private var first: InstancedFrame.Batch? = null
        override fun `polydium$instanced`() = first
        override fun `polydium$setInstanced`(first: InstancedFrame.Batch?) {
            this.first = first
        }
    }

    //? if >= 26.2 {
    @Test
    fun `mobs are grouped by draw and model, each with its own light, overlay, colour and parts`() {
        val frame = InstancedFrame()
        val pipeline = InstancedPipelines.instanced(checkNotNull(InstancedPipelines.pipelineOf(solid)))
        val models = List(2) { InstancedModel.of(cow().root()) }
        val draws = List(2) { Draw() }
        repeat(3) { _ ->
            // Enough to outgrow the first buffers
            repeat(400) { i -> frame.add(draws[i % 2], models[i / 2 % 2], pipeline, Matrix4f().translation(i.toFloat(), 0F, 0F), 1000 + i, 2000 + i, 0x01020300 + (i and 0xFF)) }
            val instances = frame.packInstances().order(ByteOrder.nativeOrder())
            val matrices = frame.matrixBytes().order(ByteOrder.nativeOrder())
            assertEquals(400 * InstancedPipelines.INSTANCE_BYTES, instances.remaining())
            assertEquals(400 * 6 * InstancedModel.MATRIX_BYTES, matrices.remaining())
            val seen = HashSet<Int>()
            for (d in 0..1) {
                val batches = generateSequence(draws[d].`polydium$instanced`()) { it.next }.toList()
                assertEquals(models, batches.map { it.model })
                for (batch in batches) repeat(batch.count) { n ->
                    val at = batch.firstByte + n * InstancedPipelines.INSTANCE_BYTES
                    val i = instances.getInt(at + 8) - 1000
                    assertTrue(seen.add(i))
                    assertEquals(d, i % 2)
                    assertSame(models[i / 2 % 2], batch.model)
                    assertEquals(listOf<Byte>(2, 3, i.toByte(), 1), List(4) { instances.get(at + it) })
                    assertEquals(2000 + i, instances.getInt(at + 4))
                    assertEquals(i * 6, instances.getInt(at + 12))
                    val translated = matrices.getFloat(i * 6 * InstancedModel.MATRIX_BYTES + 12)
                    assertTrue(translated in i - 1F..i + 1F)
                }
            }
            assertEquals(400, seen.size)
            frame.clear()
            assertTrue(frame.isEmpty)
            draws.forEach { it.`polydium$setInstanced`(null) }
        }
        frame.close()
    }
    //?} else {
    /*@Test
    fun `mobs are grouped by draw and model, in blocks the shader can read`() {
        val frame = InstancedFrame()
        val pipeline = InstancedPipelines.instanced(checkNotNull(InstancedPipelines.pipelineOf(solid)))
        val models = List(2) { InstancedModel.of(cow().root()) }
        val draws = List(2) { Draw() }
        val vectors = 1 + 6 * 3
        repeat(3) { _ ->
            // Enough to outgrow the first buffers and to need several blocks each
            repeat(800) { i -> frame.add(draws[i % 2], models[i / 2 % 2], pipeline, Matrix4f().translation(i.toFloat(), 0F, 0F), 1000 + i, 2000 + i, 0x01020300 + (i and 0xFF)) }
            val blocks = frame.packBlocks(256).order(ByteOrder.nativeOrder())
            val seen = HashSet<Int>()
            for (d in 0..1) {
                val batches = generateSequence(draws[d].`polydium$instanced`()) { it.next }.toList()
                assertEquals(models, batches.map { it.model })
                for (batch in batches) {
                    assertEquals(4, batch.blocks())
                    repeat(batch.count) { n ->
                        val block = batch.firstByte + n / batch.perBlock() * batch.blockStride(256)
                        assertEquals(0, block % 256)
                        assertTrue(block + InstancedPipelines.BLOCK_BYTES <= blocks.limit())
                        assertEquals(vectors, blocks.getInt(block))
                        val inBlock = 16 * (1 + n % batch.perBlock() * vectors)
                        assertTrue(inBlock + vectors * 16 <= InstancedPipelines.BLOCK_BYTES)
                        val at = block + inBlock
                        val i = blocks.getInt(at + 8) - 1000
                        assertTrue(seen.add(i))
                        assertEquals(d, i % 2)
                        assertSame(models[i / 2 % 2], batch.model)
                        assertEquals(listOf<Byte>(2, 3, i.toByte(), 1), List(4) { blocks.get(at + it) })
                        assertEquals(2000 + i, blocks.getInt(at + 4))
                        assertTrue(blocks.getFloat(at + 16 + 12) in i - 1F..i + 1F)
                    }
                }
            }
            assertEquals(800, seen.size)
            frame.clear()
            assertTrue(frame.isEmpty)
            draws.forEach { it.`polydium$setInstanced`(null) }
        }
        frame.close()
    }
    *///?}

    @Test
    fun `buffer sizes are powers of two`() {
        assertEquals(1 shl 16, InstancedFrame.bufferSize(0))
        assertEquals(1 shl 16, InstancedFrame.bufferSize(1 shl 16))
        assertEquals(1 shl 17, InstancedFrame.bufferSize((1 shl 16) + 1))
        assertEquals(1 shl 20, InstancedFrame.bufferSize(ModelInstancing.MAX_PARTS * InstancedModel.MATRIX_BYTES))
    }
}
//?}
