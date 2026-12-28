//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.RenderPass
//? if >= 26.2 {
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
//?} else
//import com.mojang.blaze3d.vertex.VertexFormat.Mode as PrimitiveTopology
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import java.util.Locale
import java.util.function.BooleanSupplier
import java.util.function.LongSupplier
import kotlin.math.sign
import net.minecraft.client.Minecraft
import net.minecraft.client.model.Model
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.`object`.skull.SkullModelBase
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState
//? if >= 26.2 {
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
//?} else
//import net.minecraft.client.renderer.SubmitNodeStorage
//? if >= 26.2
import net.minecraft.client.renderer.rendertype.PreparedRenderType
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.repository.BuiltInPackSource
import org.joml.Matrix3fc
import org.joml.Matrix4fc
import org.polyfrost.polydium.client.PolydiumToggles
import org.slf4j.LoggerFactory
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged
//? if < 26.3
//import java.util.OptionalDouble
//? if = 26.2
//import java.util.Optional
//? if < 26.2 {
/*import java.util.OptionalInt
import org.joml.Vector3f
import org.joml.Vector4f
*///?}

//? if >= 26.2 {
private typealias ModelSubmit = ModelFeatureRenderer.Submit<*>
//?} else
//private typealias ModelSubmit = SubmitNodeStorage.ModelSubmit<*>

// On ModelFeatureRenderer.Submit, or SubmitNodeStorage.ModelSubmit before 26.2
interface ModelInstancingLayer {
    fun `polydium$joinMob`(mob: ModelInstancing.Mob, serial: Int) {
        throw UnsupportedOperationException()
    }

    fun `polydium$isInstanced`(): Boolean {
        throw UnsupportedOperationException()
    }
}

//? if >= 26.2 {
// On RenderTypeFeatureRenderer
interface ModelInstancingRenderer {
    fun `polydium$instancedFrame`(): InstancedFrame {
        throw UnsupportedOperationException()
    }

    fun `polydium$currentDraw`(): InstancedDraw? {
        throw UnsupportedOperationException()
    }

    fun `polydium$currentType`(): RenderType? {
        throw UnsupportedOperationException()
    }
}
//?}

// On RenderType
interface ModelInstancingTypeCache {
    fun `polydium$instancedType`(): ModelInstancing.Type? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setInstancedType`(type: ModelInstancing.Type) {
        throw UnsupportedOperationException()
    }

    fun `polydium$opaqueType`(): ModelInstancing.OpaqueType? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setOpaqueType`(type: ModelInstancing.OpaqueType) {
        throw UnsupportedOperationException()
    }
}

// On Model
interface ModelInstancingModelCache {
    fun `polydium$instancedMesh`(): ModelInstancing.Mesh? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setInstancedMesh`(mesh: ModelInstancing.Mesh) {
        throw UnsupportedOperationException()
    }
}

// Draws mobs from meshes that stay on the GPU, writing one small matrix per body part per frame instead of every vertex.
//
// A mob takes this path with all its layers or not at all: the GPU rounds positions differently than the CPU does, and
// clothes lie exactly on the skin. EntityRenderDispatcher.submit opens a Mob, every model submit made inside is judged as
// it is constructed, and all submits exist before the first is prepared, so by then the answer covers the whole mob.
// Players are judged in two halves, the skin and what they wear, which never share a surface: armor often glints.
// Render thread only.
object ModelInstancing {
    // Below this the two buffers cost more than the vertices they replace
    internal const val MIN_MOBS = 16

    // 65536 texels is all OpenGL and Vulkan promise for a texel buffer
    internal const val MAX_PARTS = 65536 / 3

    private const val SETTLED_FRAMES = 3
    private const val SWEEP_FRAMES = 600
    private const val UNUSED_FRAMES = 3600
    private const val REPORT_MOBS = 100
    private const val REPORT_NANOS = 10_000_000_000L
    private const val REPORTED_REASONS = 5

    private const val SHADER_PACK = "shader pack in use"
    private const val TOO_FEW = "fewer than $MIN_MOBS mobs"
    private val SHADERS = arrayOf("shaders/core/entity.vsh", "shaders/core/entity.fsh")

    // Xaero's only watches the one mob it draws for a radar icon, too few to be instanced
    private val KNOWN_MODEL_MIXINS = arrayOf("net.caffeinemc.mods.sodium.", "traben.", "dev.tr7zw.skinlayers.", "net.fabricmc.fabric.", "org.embeddedt.modernfix.", "xaero.common.mixin.MixinModelPart")
    private val LOGGER = LoggerFactory.getLogger("polydium/perf")

    // Reused; the serial tells a mob's own submits from those of an earlier one
    class Mob {
        @JvmField internal var outer: Mob? = null

        @JvmField internal var serial = 0

        @JvmField internal var models = 0

        @JvmField internal var parts = 0

        @JvmField internal var reason: String? = null

        // For players only: the first model submitted, and the half that all others belong to
        @JvmField internal var body: Model<*>? = null

        @JvmField internal var worn: Mob? = null
    }

    // The type itself if it has to stay
    class OpaqueType internal constructor(@JvmField internal val epoch: Int, @JvmField internal val type: RenderType)

    // Either a reason or a pipeline
    class Type internal constructor(
        @JvmField internal val epoch: Int,
        @JvmField internal val reason: String?,
        @JvmField internal val pipeline: RenderPipeline?,
    ) /*? if < 26.2 {*//*: InstancedDraw *//*?}*/{
        //? if < 26.2 {
        /*private var first: InstancedFrame.Batch? = null

        override fun `polydium$instanced`(): InstancedFrame.Batch? = this.first

        override fun `polydium$setInstanced`(first: InstancedFrame.Batch?) {
            this.first = first
        }
        *///?}
    }

    // Either a reason or a model
    class Mesh internal constructor(@JvmField internal val epoch: Int) {
        @JvmField internal var reason: String? = "new model"

        @JvmField internal var model: InstancedModel? = null

        @JvmField internal var frame = -1L

        @JvmField internal var frames = 0
    }

    private val MOBS = ArrayList<Mob>()
    private val UPLOADED = ArrayList<InstancedModel>()
    private val FRAMES = ArrayList<InstancedFrame>()
    private val BUFFERS = FrameBufferPool<GpuBuffer>(
        { size -> RenderSystem.getDevice().createBuffer({ "Polydium model instances" }, GpuBuffer.USAGE_COPY_DST or /*? if >= 26.2 {*/GpuBuffer.USAGE_VERTEX or GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER/*?} else {*//*GpuBuffer.USAGE_UNIFORM*//*?}*/, size.toLong()) },
        { RenderSystem.getDevice().createCommandEncoder().createFence() },
    )

    //? if < 26.2 {
    /*// The types drawn by the current call of ModelFeatureRenderer.renderBatch
    private val GROUP = ArrayList<RenderType>()
    *///?}

    private val SKIN_LAYER: (ModelPart) -> Any? = { SkinLayerModels.mesh(it) }

    // Replaced by tests
    @JvmField internal var compiler: (RenderPipeline) -> Boolean = { InstancedPipelines.compiles(it) }

    @JvmField internal var uploader: (InstancedModel) -> Unit = { it.upload() }

    // Not a Kotlin function type, which would box the time every frame
    @JvmField internal var clock = LongSupplier { System.nanoTime() }

    // Not a Kotlin function type, which would look up a Boolean for every mob
    @JvmField internal var shaderPackInUse = BooleanSupplier { IrisShaders.packInUse() }

    private var on = false
    private var failed = false

    @JvmField internal var closed = false

    private var announced = false
    private var drawing = false

    // Why no mob at all qualifies, or null
    private var everything: String? = null
    private var shaderPack: String? = null

    @JvmField internal var modelMixin: String? = null

    @JvmField internal var checkedEpoch = -1

    @JvmField internal var epoch = 0

    private var etfManager: Any? = null
    private var frame = 0L
    private var mobsUsed = 0

    // Since the frame began, whether they qualify or not
    private var mobsSeen = 0
    private var serials = 0
    private var current: Mob? = null
    private var preparing: InstancedFrame? = null
    private var pendingMobs = 0
    private var pendingParts = 0

    private val REASONS = Object2IntOpenHashMap<String>()

    @JvmField internal var reported = false

    private var reportSince = 0L

    @JvmField internal var reportFrames = 0

    private var frameNew = 0
    private var frameOld = 0
    private var totalNew = 0L
    private var totalOld = 0L

    // The toggle is read here only, so a live switch never splits a frame
    @JvmStatic fun beginFrame() {
        if (closed) {
            return
        }
        if (on) {
            report()
        }
        frame++
        on = PolydiumToggles.modelInstancing && !failed
        current = null
        mobsUsed = 0
        val seen = mobsSeen
        mobsSeen = 0
        pendingMobs = 0
        pendingParts = 0
        BUFFERS.endFrame()
        if (frame % SWEEP_FRAMES == 0L) {
            closeMeshes(frame - UNUSED_FRAMES)
        }
        if (!on) {
            return
        }
        if (EtfTextures.LOADED) {
            val manager = EtfTextures.manager()
            if (manager !== etfManager) {
                etfManager = manager
                epoch++
            }
        }
        if (checkedEpoch != epoch) {
            checkedEpoch = epoch
            closeMeshes(Long.MAX_VALUE)
            shaderPack = shaderPack()
            if (modelMixin == null) {
                modelMixin = modelMixin()
            }
        }
        // Going by the last frame, so that a few mobs never compile a pipeline or upload a mesh
        everything = when {
            shaderPackInUse.asBoolean -> SHADER_PACK
            shaderPack != null -> shaderPack
            !modelMixin.isNullOrEmpty() -> modelMixin
            seen < MIN_MOBS -> TOO_FEW
            else -> null
        }
    }

    // Off until the next frame has checked the new shaders
    @JvmStatic fun resourcesReloaded() {
        epoch++
        on = false
    }

    @JvmStatic fun newFrame(): InstancedFrame {
        val instanced = InstancedFrame()
        FRAMES.add(instanced)
        return instanced
    }

    // With the renderer, while the device is still there. Without a frame or a mob begun, nothing is created again.
    @JvmStatic fun close() {
        closed = true
        on = false
        drawing = false
        current = null
        preparing = null
        for (instanced in FRAMES) {
            instanced.close()
        }
        FRAMES.clear()
        closeMeshes(Long.MAX_VALUE)
        BUFFERS.close()
    }

    private fun closeMeshes(unusedSince: Long) {
        for (i in UPLOADED.size - 1 downTo 0) {
            val model = UPLOADED[i]
            if (model.lastSeen < unusedSince) {
                model.close()
                UPLOADED.removeAt(i)
            }
        }
    }

    private fun shaderPack(): String? {
        for (shader in SHADERS) {
            val pack = Minecraft.getInstance().resourceManager.getResource(Identifier.withDefaultNamespace(shader)).map { it.sourcePackId() }.orElse("nothing")
            if (pack != BuiltInPackSource.VANILLA_ID) {
                return "entity shader from $pack"
            }
        }
        return null
    }

    // Another mod's hooks in these classes would not run on this path; empty if there are none we don't know
    internal fun modelMixin(): String {
        for (type in arrayOf(Model::class.java, ModelPart::class.java, ModelPart.Cube::class.java)) {
            for (method in type.declaredMethods) {
                val merged = method.getAnnotation(MixinMerged::class.java)
                if (merged != null && !isKnown(merged.mixin) && !DirectVertexBuffers.harmless(merged.mixin, method)) {
                    LOGGER.info("Mobs are not drawn from GPU meshes: {} is modified by {}", type.simpleName, merged.mixin)
                    return "models modified by ${merged.mixin}"
                }
            }
        }
        return ""
    }

    private fun isKnown(mixin: String): Boolean = KNOWN_MODEL_MIXINS.any { mixin.startsWith(it) }

    private fun fail(what: String, cause: Throwable?) {
        if (!failed) {
            failed = true
            LOGGER.error("Mobs are no longer drawn from GPU meshes this session: {}", what, cause)
        }
    }

    @JvmStatic fun beginEntity(state: EntityRenderState) {
        if (state is LivingEntityRenderState) {
            mobsSeen++
        }
        // Asked again here: Iris may start its pack only as the level starts to render
        if (on && everything == null && shaderPackInUse.asBoolean) {
            everything = SHADER_PACK
        }
        // Once the report is out there is no reason left to look at mobs that all take the old path
        if (!on || (everything != null && reported)) {
            return
        }
        val reason = if (state is LivingEntityRenderState) everything else "not a mob"
        val mob = nextMob(reason)
        mob.outer = current
        if (state is AvatarRenderState) {
            mob.worn = nextMob(reason)
        }
        current = mob
    }

    private fun nextMob(reason: String?): Mob {
        if (mobsUsed == MOBS.size) {
            MOBS.add(Mob())
        }
        val mob = MOBS[mobsUsed++]
        mob.serial = ++serials
        mob.models = 0
        mob.parts = 0
        mob.reason = reason
        mob.body = null
        mob.worn = null
        return mob
    }

    @JvmStatic fun endEntity(state: EntityRenderState) {
        val mob = current ?: return
        current = mob.outer
        mob.outer = null
        mob.body = null
        if (mob.models == 0 || state !is LivingEntityRenderState) {
            return
        }
        if (mob.reason == null && pendingParts + mob.parts > MAX_PARTS) {
            mob.reason = "too many mobs"
        }
        val reason = mob.reason
        if (reason == null) {
            pendingParts += mob.parts
            pendingMobs++
        } else {
            count(reason, 1)
        }
        // Not counted: it is still one mob
        val worn = mob.worn ?: return
        if (worn.reason == null) {
            if (pendingParts + worn.parts > MAX_PARTS) {
                worn.reason = "too many mobs"
            } else {
                pendingParts += worn.parts
            }
        }
    }

    internal fun isSearching(): Boolean = on && everything == null

    // Looked up once per type and epoch
    internal fun opaque(type: RenderType, texture: Identifier): RenderType {
        var opaque = type.`polydium$opaqueType`()
        if (opaque == null || opaque.epoch != epoch) {
            opaque = OpaqueType(epoch, OpaqueSkins.find(type, texture))
            type.`polydium$setOpaqueType`(opaque)
        }
        return opaque.type
    }

    // Every model submit, as it is constructed
    @JvmStatic fun submitted(submit: ModelSubmit, renderType: RenderType, layer: ModelInstancingLayer) {
        val mob = half(current ?: return, submit.model())
        layer.`polydium$joinMob`(mob, mob.serial)
        mob.models++
        if (mob.reason == null) {
            mob.reason = judge(submit, renderType, mob)
        }
    }

    private fun half(mob: Mob, model: Model<*>): Mob {
        val worn = mob.worn ?: return mob
        if (mob.body == null) {
            mob.body = model
        }
        return if (mob.body === model) mob else worn
    }

    private fun judge(submit: ModelSubmit, renderType: RenderType, mob: Mob): String? {
        val type = type(renderType)
        if (type.reason != null) {
            return type.reason
        }
        if (/*? if >= 26.3 {*/submit.uvMapping()/*?} else {*//*submit.sprite()*//*?}*/ != null || submit./*? if >= 26.2 {*/sheetedDecalPose()/*?} else {*//*crumblingOverlay()*//*?}*/ != null) {
            return "remapped texture coordinates"
        }
        val mesh = mesh(submit.model())
        val model = mesh.model ?: return mesh.reason
        if (!isPlain(submit.pose().pose(), submit.pose().normal())) {
            return "unusual pose"
        }
        mob.parts += model.slotCount()
        return null
    }

    @JvmStatic fun isInstanced(mob: Mob?, serial: Int): Boolean = drawing && mob != null && mob.serial == serial && mob.reason == null

    private fun type(renderType: RenderType): Type {
        var type = renderType.`polydium$instancedType`()
        if (type == null || type.epoch != epoch) {
            var reason = reason(renderType)
            var pipeline: RenderPipeline? = null
            if (reason == null) {
                pipeline = InstancedPipelines.pipelineOf(renderType)?.let { InstancedPipelines.instanced(it) }
                if (pipeline == null || !compiles(pipeline)) {
                    reason = "pipeline failed to compile"
                }
            }
            type = Type(epoch, reason, pipeline)
            renderType.`polydium$setInstancedType`(type)
        }
        return type
    }

    internal fun reason(type: RenderType): String? {
        if (type.isOutline) {
            return "glowing outline"
        }
        val pipeline = InstancedPipelines.pipelineOf(type)
        if (pipeline == null || type.sortOnUpload() || !InstancedPipelines.supports(pipeline)) {
            return (if (type./*? if >= 26.1 {*/hasBlending()/*?} else {*//*pipeline().blendFunction.isPresent*//*?}*/) "translucent layer: " else "special layer: ") + (pipeline?.location?.path ?: type)
        }
        return if (EtfTextures.redraws(type)) "emissive or enchanted texture" else null
    }

    private fun compiles(pipeline: RenderPipeline): Boolean {
        try {
            if (compiler(pipeline)) {
                return true
            }
            fail("could not compile ${pipeline.location}", null)
        } catch (e: RuntimeException) {
            fail("could not compile ${pipeline.location}", e)
        }
        return false
    }

    // Looked up once per model and frame, and not built before the model has been seen for a few frames: a mod that creates
    // models as it goes would otherwise upload one each time.
    private fun mesh(model: Model<*>): Mesh {
        var mesh = model.`polydium$instancedMesh`()
        if (mesh == null || mesh.epoch != epoch) {
            mesh = Mesh(epoch)
            model.`polydium$setInstancedMesh`(mesh)
        }
        if (mesh.frame == frame) {
            return mesh
        }
        mesh.frame = frame
        val known = mesh.model
        if (known != null) {
            if (!known.isCurrent) {
                mesh.model = null
                mesh.frames = 0
                mesh.reason = "model changed shape"
            } else {
                known.lastSeen = frame
                if (known.vertexBuffer() == null) {
                    upload(mesh, known)
                }
            }
        } else if (++mesh.frames >= SETTLED_FRAMES) {
            build(mesh, model)
        }
        return mesh
    }

    private fun build(mesh: Mesh, model: Model<*>) {
        mesh.reason = reason(model)
        if (mesh.reason == null) {
            val built = InstancedModel.of(model.root())
            //? if < 26.2 {
            /*if (16 + 16 + built.slotCount() * InstancedModel.MATRIX_BYTES > InstancedPipelines.BLOCK_BYTES) {
                mesh.reason = "too many parts"
                mesh.frames = -SWEEP_FRAMES
                return
            }
            *///?}
            if (built.vertexCount() != 0) {
                mesh.model = built
                built.lastSeen = frame
                upload(mesh, built)
                return
            }
            mesh.reason = "empty model"
        }
        // Looked at again after a while, in case a mod is done with it
        mesh.frames = -SWEEP_FRAMES
    }

    private fun reason(model: Model<*>): String? {
        // 3D Skin Layers attaches its meshes in setupAnim, after the choice is made. A player's are looked at in add.
        if (SkinLayerModels.LOADED && (model is SkullModelBase || (model is PlayerModel && !SkinLayerModels.SUPPORTED))) {
            return "3D skin layers"
        }
        return InstancedModel.unsupported(model.root())
    }

    private fun upload(mesh: Mesh, model: InstancedModel) {
        try {
            uploader(model)
            UPLOADED.add(model)
        } catch (e: RuntimeException) {
            model.close()
            mesh.model = null
            mesh.reason = "mesh failed to upload"
            fail("could not upload a model", e)
        }
    }

    // The shader derives normals from the position matrix. Holds for anything built with translate, rotate and scale.
    internal fun isPlain(pose: Matrix4fc, normal: Matrix3fc): Boolean {
        if (pose.m03() != 0.0F || pose.m13() != 0.0F || pose.m23() != 0.0F || pose.m33() != 1.0F) {
            return false
        }
        val ax = pose.m11() * pose.m22() - pose.m12() * pose.m21()
        val ay = pose.m12() * pose.m20() - pose.m10() * pose.m22()
        val az = pose.m10() * pose.m21() - pose.m11() * pose.m20()
        val bx = pose.m21() * pose.m02() - pose.m22() * pose.m01()
        val by = pose.m22() * pose.m00() - pose.m20() * pose.m02()
        val bz = pose.m20() * pose.m01() - pose.m21() * pose.m00()
        val cx = pose.m01() * pose.m12() - pose.m02() * pose.m11()
        val cy = pose.m02() * pose.m10() - pose.m00() * pose.m12()
        val cz = pose.m00() * pose.m11() - pose.m01() * pose.m10()
        val side = sign(pose.m00() * ax + pose.m01() * ay + pose.m02() * az)
        return side != 0.0F && sameDirection(side * ax, side * ay, side * az, normal.m00(), normal.m01(), normal.m02())
            && sameDirection(side * bx, side * by, side * bz, normal.m10(), normal.m11(), normal.m12())
            && sameDirection(side * cx, side * cy, side * cz, normal.m20(), normal.m21(), normal.m22())
    }

    private fun sameDirection(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Boolean {
        val dot = ax * bx + ay * by + az * bz
        return dot > 0.0F && dot * dot >= 0.9999F * (ax * ax + ay * ay + az * az) * (bx * bx + by * by + bz * bz)
    }

    @JvmStatic fun beginPrepare() {
        //? if >= 26.2
        preparing = null
        drawing = on && !failed && pendingMobs >= MIN_MOBS
    }

    //? if >= 26.2 {
    // After setupAnim, in place of writing the model's vertices. False if they have to be written after all: Entity Texture
    // Features swaps the render type of whole entities only as it is used.
    @JvmStatic fun add(submit: ModelSubmit, renderer: ModelInstancingRenderer, poseStack: PoseStack, light: Int, overlay: Int, color: Int): Boolean {
        if (renderer.`polydium$currentType`() !== submit.renderType()) {
            return false
        }
        val draw = renderer.`polydium$currentDraw`() ?: return false
        val model = posed(submit.model()) ?: return false
        val pipeline = type(submit.renderType()).pipeline ?: return false
        val instanced = renderer.`polydium$instancedFrame`()
        preparing = instanced
        instanced.add(draw, model, pipeline, poseStack.last().pose(), light, overlay, color)
        return true
    }
    //?} else {
    /*// After setupAnim, in place of writing the model's vertices. False if they have to be written after all.
    @JvmStatic fun add(submit: ModelSubmit, renderType: RenderType, poseStack: PoseStack, light: Int, overlay: Int, color: Int): Boolean {
        val type = type(renderType)
        val pipeline = type.pipeline ?: return false
        val model = posed(submit.model()) ?: return false
        val instanced = preparing ?: newFrame().also { preparing = it }
        if (type.`polydium$instanced`() == null) {
            GROUP.add(renderType)
        }
        instanced.add(type, model, pipeline, poseStack.last().pose(), light, overlay, color)
        return true
    }
    *///?}

    private fun posed(model: Model<*>): InstancedModel? {
        val base = mesh(model).model ?: return null
        return if (SkinLayerModels.SUPPORTED && model is PlayerModel) withSkinLayers(base) else base
    }

    // Null if a mesh has to draw itself
    private fun withSkinLayers(base: InstancedModel): InstancedModel? {
        val first = base.firstMesh(SKIN_LAYER) ?: return base
        val cache = first as? SkinLayerModelCache ?: return null
        var model = cache.`polydium$instancedModel`()
        if (model == null || !model.matches(base, SKIN_LAYER)) {
            model?.lastSeen = -1L
            model = base.withMeshes(SkinLayerModels, SKIN_LAYER) ?: return null
            cache.`polydium$setInstancedModel`(model)
        }
        model.lastSeen = frame
        if (model.vertexBuffer() == null) {
            try {
                uploader(model)
                UPLOADED.add(model)
            } catch (e: RuntimeException) {
                model.close()
                fail("could not upload a player", e)
                return null
            }
        }
        return model
    }

    // Outside render passes, next to vanilla's own upload
    @JvmStatic fun endPrepare() {
        //? if >= 26.2 {
        val instanced = preparing
        if (instanced != null && !instanced.isEmpty) {
            instanced.upload({ BUFFERS.acquire(it) }, { buffer, data -> RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0L, data.remaining().toLong()), data) })
            announce()
        }
        preparing = null
        //?}
        if (drawing) {
            frameNew += pendingMobs
        } else if (pendingMobs > 0) {
            count(TOO_FEW, pendingMobs)
        }
        drawing = false
        pendingMobs = 0
        pendingParts = 0
    }

    private fun announce() {
        if (!announced) {
            announced = true
            LOGGER.info("Drawing mobs from meshes on the GPU")
        }
    }

    //? if >= 26.3 {
    @JvmStatic fun draw(instanced: InstancedFrame, first: InstancedFrame.Batch, type: PreparedRenderType, renderPass: RenderPass) {
        val pipeline = first.pipeline ?: return
        //? if >= 26.4 {
        val compiled = RenderSystem.getCompiledPipelineNullable(pipeline, renderPass.activeSubpass())
        //?} else {
        /*val compiled = RenderSystem.getCompiledPipelineNullable(pipeline)
        *///?}
        if (compiled == null) {
            fail("could not compile ${pipeline.location}", null)
            return
        }
        renderPass.pushDebugGroup { "Polydium instanced ${type.name()}" }
        renderPass.setPipeline(compiled)
        drawBatches(instanced, first, type, renderPass)
        renderPass.popDebugGroup()
    }
    //?} else if >= 26.2 {
    /*@JvmStatic fun draw(instanced: InstancedFrame, first: InstancedFrame.Batch, type: PreparedRenderType) {
        val pipeline = first.pipeline ?: return
        val target = type.outputTarget().renderTarget
        val color = RenderSystem.outputColorTextureOverride ?: target.colorTextureView ?: return
        val depth = if (target.useDepth) RenderSystem.outputDepthTextureOverride ?: target.depthTextureView else null
        RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium instanced models" }, color, Optional.empty(), depth, OptionalDouble.empty()).use { renderPass ->
            renderPass.setPipeline(pipeline)
            drawBatches(instanced, first, type, renderPass)
        }
    }
    *///?}

    //? if >= 26.2 {
    private fun drawBatches(instanced: InstancedFrame, first: InstancedFrame.Batch, type: PreparedRenderType, renderPass: RenderPass) {
        // Both are set by the time anything is drawn
        val matrices = instanced.matrixBuffer ?: return
        val instances = instanced.instanceBuffer ?: return
        //? if < 26.4 {
        /*if (type.scissorState().enabled()) {
            renderPass.enableScissor(type.scissorState().x(), type.scissorState().y(), type.scissorState().width(), type.scissorState().height())
        }
        *///?}
        RenderSystem.bindDefaultUniforms(renderPass)
        renderPass.setUniform("DynamicTransforms", type.dynamicTransforms())
        for (texture in type.textures()) {
            renderPass./*? if >= 26.3 {*/setUniform/*?} else {*//*bindTexture*//*?}*/(texture.name(), texture.textureView(), texture.sampler())
        }
        renderPass.setUniform(InstancedPipelines.PARTS, matrices)

        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)
        var batch: InstancedFrame.Batch? = first
        while (batch != null) {
            val model = batch.model
            val vertices = model?.vertexBuffer()
            if (model != null && vertices != null) {
                // Big enough since the mesh was uploaded; vanilla only ever grows it
                val indexBuffer = indices.getBuffer(model.indexCount())
                renderPass.setIndexBuffer(indexBuffer, indices.type())
                renderPass.setVertexBuffer(0, vertices.slice())
                renderPass.setVertexBuffer(1, instances.slice(batch.firstByte.toLong(), batch.count.toLong() * InstancedPipelines.INSTANCE_BYTES))
                renderPass.drawIndexed(model.indexCount(), batch.count, 0, 0, 0)
            }
            batch = batch.next
        }
    }
    //?} else {
    /*// Before anything of a later order or translucent is drawn
    @JvmStatic fun drawGroup() {
        val instanced = preparing ?: return
        if (instanced.isEmpty) {
            return
        }
        val alignment = RenderSystem.getDevice().uniformOffsetAlignment
        instanced.upload(alignment, { BUFFERS.acquire(it) }, { buffer, data -> RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0L, data.remaining().toLong()), data) })
        for (renderType in GROUP) {
            val type = type(renderType)
            draw(instanced, type.`polydium$instanced`(), renderType, alignment)
            type.`polydium$setInstanced`(null)
        }
        GROUP.clear()
        instanced.clear()
        announce()
    }

    // As RenderType.draw
    private fun draw(instanced: InstancedFrame, first: InstancedFrame.Batch?, type: RenderType, alignment: Int) {
        val pipeline = first?.pipeline ?: return
        val instances = instanced.instanceBuffer ?: return
        val state = type.state
        val modelView = RenderSystem.getModelViewStack()
        modelView.pushMatrix()
        state.layeringTransform.modifier?.accept(modelView)
        val transforms = RenderSystem.getDynamicUniforms().writeTransform(modelView, Vector4f(1.0F), Vector3f(), state.textureTransform.matrix)
        modelView.popMatrix()
        val textures = state.textures
        val target = state.outputTarget.renderTarget
        val color = RenderSystem.outputColorTextureOverride ?: target.colorTextureView ?: return
        val depth = if (target.useDepth) RenderSystem.outputDepthTextureOverride ?: target.depthTextureView else null
        RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Polydium instanced models" }, color, OptionalInt.empty(), depth, OptionalDouble.empty()).use { renderPass ->
            renderPass.setPipeline(pipeline)
            val scissor = RenderSystem.getScissorStateForRenderTypeDraws()
            if (scissor.enabled()) {
                renderPass.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height())
            }
            RenderSystem.bindDefaultUniforms(renderPass)
            renderPass.setUniform("DynamicTransforms", transforms)
            for ((name, texture) in textures) {
                renderPass.bindTexture(name, texture.textureView(), texture.sampler())
            }
            drawBatches(first, instances, renderPass, alignment)
        }
    }

    private fun drawBatches(first: InstancedFrame.Batch, instances: GpuBuffer, renderPass: RenderPass, alignment: Int) {
        val indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS)
        var batch: InstancedFrame.Batch? = first
        while (batch != null) {
            val model = batch.model
            val vertices = model?.vertexBuffer()
            if (model != null && vertices != null) {
                // Big enough since the mesh was uploaded; vanilla only ever grows it
                val indexBuffer = indices.getBuffer(model.indexCount())
                renderPass.setIndexBuffer(indexBuffer, indices.type())
                renderPass.setVertexBuffer(0, vertices)
                for (block in 0 until batch.blocks()) {
                    val from = batch.firstByte + block * batch.blockStride(alignment)
                    renderPass.setUniform(InstancedPipelines.PARTS, instances.slice(from.toLong(), InstancedPipelines.BLOCK_BYTES.toLong()))
                    renderPass.drawIndexed(0, 0, model.indexCount(), minOf(batch.perBlock(), batch.count - block * batch.perBlock()))
                }
            }
            batch = batch.next
        }
    }
    *///?}

    private fun count(reason: String, mobs: Int) {
        frameOld += mobs
        if (!reported) {
            REASONS.addTo(reason, mobs)
        }
    }

    // Once, about ten seconds after the first frame with many mobs
    private fun report() {
        val drawn = frameNew
        val left = frameOld
        frameNew = 0
        frameOld = 0
        if (reported) {
            return
        }
        val now = clock.asLong
        if (reportFrames == 0) {
            if (drawn + left < REPORT_MOBS) {
                REASONS.clear()
                return
            }
            reportSince = now
            totalNew = 0L
            totalOld = 0L
        }
        if (drawn + left > 0) {
            reportFrames++
            totalNew += drawn
            totalOld += left
        }
        if (now - reportSince < REPORT_NANOS) {
            return
        }
        reported = true
        LOGGER.info(summary())
        REASONS.clear()
    }

    private fun summary(): String {
        val frames = reportFrames.toDouble()
        val text = StringBuilder(String.format(Locale.ROOT, "Mobs per frame over %d frames: %.1f drawn from meshes on the GPU, %.1f the old way", reportFrames, totalNew / frames, totalOld / frames))
        for (entry in REASONS.object2IntEntrySet().sortedByDescending { it.intValue }.take(REPORTED_REASONS)) {
            text.append(String.format(Locale.ROOT, "; %.1f: %s", entry.intValue / frames, entry.key))
        }
        return text.toString()
    }
}
//?}
