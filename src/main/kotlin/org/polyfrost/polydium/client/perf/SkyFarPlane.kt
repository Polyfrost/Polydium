//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.5 {
//? if < 26.2
/*import com.mojang.blaze3d.shaders.UniformType*/
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.minecraft.client.Minecraft
//?}
import com.mojang.renderpearl.api.pipeline.BlendFunction
//? if >= 26.1 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
//?}
//? if < 26.1
/*import com.mojang.blaze3d.platform.DepthTestFunction*/
//? if >= 26.2
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.blaze3d.pipeline.RenderPipeline
//? if >= 26.3
import com.mojang.renderpearl.api.pipeline.ShaderType
//? if < 26.2
/*import com.mojang.blaze3d.vertex.VertexFormat*/
import net.fabricmc.loader.api.FabricLoader
//? if >= 26.2
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.SkyRenderer
//? if >= 1.21.11 && < 26.2 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType
*///?}
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.SkyRenderState
//?} else {
/*import net.minecraft.client.renderer.state.SkyRenderState
*///?}
import net.minecraft.resources.Identifier
import net.minecraft.world.level.dimension.DimensionType
//? if >= 26.4
import org.joml.Vector4f
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
//? if >= 26.3 && < 26.4 {
/*import org.slf4j.LoggerFactory
*///?}

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
//? if >= 26.1 && < 26.2
/*import java.lang.reflect.Method*/
import java.util.IdentityHashMap
//? if < 26.2
/*import java.util.Optional*/
import java.util.concurrent.ConcurrentHashMap
import java.util.stream.Stream

object SkyFarPlane {
    internal const val DEFINE = "POLYDIUM_FAR_PLANE"
    internal const val EXACT_DEFINE = "POLYDIUM_FAR_PLANE_EXACT"
    private const val POSITION = "gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);"
    private const val SKY_SHADER = "minecraft:shaders/core/sky.vsh"
    private const val ATMOSPHERICS_SKY_POSITION = "gl_Position = ProjMat * ModelViewMat * vec4(clampedPosition, 1.0);"
    private const val CIRRUS_POSITION = "gl_Position = clipPosition;"
    private val SHADERS = setOf(SKY_SHADER, "minecraft:shaders/core/stars.vsh", "minecraft:shaders/core/position_color.vsh", "minecraft:shaders/core/position_tex.vsh")
    private const val POSITION_TEX_COLOR_SHADER = "minecraft:shaders/core/position_tex_color.vsh"
    private const val CIRRUS_MASK_SHADER = "cirrus:shaders/core/cirrus_cloud_mask.vsh"

    //? if >= 26.4 {
    private const val SKY_OCCLUDER_SHADER = "minecraft:shaders/core/sky_occluder.vsh"
    private const val SKY_OCCLUDER_POSITION = "gl_Position = vec4(position, NEAR_PLANE_DEPTH, 1.0);"

    //?}
    private val MOD_SHADERS = mapOf("nuit:shaders/core/mono_color_skybox.vsh" to POSITION, "nuit:shaders/core/textured_skybox.vsh" to POSITION, "nuit:shaders/core/multi_textured_skybox.vsh" to POSITION, "cirrus:shaders/core/cirrus_aurora.vsh" to CIRRUS_POSITION, CIRRUS_MASK_SHADER to CIRRUS_POSITION, "cirrus:shaders/core/cirrus_lightning_sky.vsh" to CIRRUS_POSITION, "cirrus:shaders/core/cirrus_milky_way.vsh" to CIRRUS_POSITION, "cirrus:shaders/core/cirrus_stars.vsh" to "gl_Position = ProjMat * ModelViewMat * vec4(expandedPosition, 1.0);", "atmospherics:shaders/core/atmospherics_smooth_sky.vsh" to POSITION, "atmospherics:shaders/core/colored_stars.vsh" to POSITION, "shine:shaders/core/shine_smooth_sky.vsh" to POSITION, "shine:shaders/core/night_sky_noise.vsh" to POSITION, "shine:shaders/core/world_haze.vsh" to "gl_Position = ProjMat * ModelViewMat * vec4(localPosition, 1.0);")
    private val PATCHED: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val SKYBOXIFY = FabricLoader.getInstance().isModLoaded("skyboxify")
    private const val SKYBOXIFY_SHADER = "skyboxify:shaders/core/custom_skybox.vsh"
    private val NUIT = FabricLoader.getInstance().isModLoaded("nuit")
    private val CIRRUS = FabricLoader.getInstance().isModLoaded("cirrus")
    private val NUIT_ACTIVE_SKYBOXES: MethodHandle? = if (NUIT) nuitActiveSkyboxes() else null
    private val OVERFLOW = FabricLoader.getInstance().isModLoaded("overflowanimations")
    private val OVERFLOW_UNHOOKED_SKY = arrayOf("planarSkyFog")
    private val OVERFLOW_SKY_OPTIONS: Array<MethodHandle>? = if (OVERFLOW) overflowSkyOptions() else null
    private val VERSEFALL = FabricLoader.getInstance().isModLoaded("spotify_mod")
    private val VERSEFALL_SKY_ACTIVE: MethodHandle? = if (VERSEFALL) versefallSkyActive() else null
    private val SKY_MOD = Stream.of("optiboxes", "vitrail", "immersivevfx").anyMatch(FabricLoader.getInstance()::isModLoaded)
    private val VOXY_CLAMP = CIRRUS && !SKY_MOD && FabricLoader.getInstance().isModLoaded("voxy")
    private const val VOXY_BLIT_SHADER = "voxy:post/blit_texture_depth_cutout.frag"
    private const val VOXY_CLAMP_SOURCE = "CLOSER_SIGN*(2.0f/((1<<24)-1))"

    @Volatile private var voxyClampPatched = false

    //? if >= 26.3 {
    private val NUIT_HOOKS = arrayOf("polydium\$farNuitBackendPipeline", "polydium\$farNuitDiscPipeline", "polydium\$hostNuitPass", "polydium\$keepNuitHostOpen")

    //?} else
    /*private val NUIT_HOOKS = arrayOf("polydium\$farNuitBackendPipeline")*/
    private val CIRRUS_HOOKS = arrayOf("polydium\$farCirrusPipeline", "polydium\$keepCirrusDepth")
    private val ATMOSPHERICS = FabricLoader.getInstance().isModLoaded("atmospherics")

    //? if >= 26.4 {
    private val ATMOSPHERICS_HOOKS = arrayOf(
        "polydium\$farAtmosphericsPipeline", "polydium\$farAtmosphericsDome", "polydium\$farAtmosphericsColoredStars",
        "polydium\$deferAtmosphericsSkyLayers", "polydium\$holdAtmosphericsHaze", "polydium\$holdAtmosphericsComets", "polydium\$farAtmosphericsCometPipeline"
    )
    private const val ATMOSPHERICS_COMETS = "com.beash.atmospherics.render.TexturedComets"

    //?} else if >= 26.3 {
    /*private val ATMOSPHERICS_HOOKS = arrayOf(
        "polydium\$farAtmosphericsPipeline", "polydium\$farAtmosphericsDome", "polydium\$farAtmosphericsColoredStars",
        "polydium\$deferAtmosphericsHaze", "polydium\$deferAtmosphericsComets", "polydium\$hostAtmosphericsHaze", "polydium\$keepAtmosphericsHazeHost",
        "polydium\$farAtmosphericsCometPipeline", "polydium\$hostAtmosphericsComets", "polydium\$keepAtmosphericsCometsHost"
    )
    private const val ATMOSPHERICS_COMETS = "com.beash.atmospherics.render.TexturedComets"
    *///?} else if >= 26.2 {
    /*private val ATMOSPHERICS_HOOKS = arrayOf("polydium\$farAtmosphericsPipeline")
    *///?} else if >= 26.1 {
    /*private val ATMOSPHERICS_HOOKS = arrayOf("polydium\$farAtmosphericsHaze", "polydium\$farAtmosphericsComets")
    private val AMBIENTFOG_HOOKS = arrayOf("polydium\$farAmbientfogHaze", "polydium\$farAmbientfogComets", "polydium\$farAtmosphericsCelestial")
    private const val ATMOSPHERICS_STARS_HOOK = "polydium\$farAtmosphericsStars"
    *///?} else
    /*private val ATMOSPHERICS_HOOKS = arrayOf("polydium\$farAtmosphericsHaze", "polydium\$farAtmosphericsComets", "polydium\$farAtmosphericsStars")*/
    private var atmosphericsHooked: Boolean? = null

    //? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3 {
    /*private val SHINE = FabricLoader.getInstance().getModContainer("shine").flatMap { it.findPath("assets/shine/shaders/core/shine_smooth_sky.vsh") }.isPresent
    private val SHINE_HOOKS = arrayOf("polydium\$farShineSphere", "polydium\$farShineSky", "polydium\$farShineSun", "polydium\$farShineStars", "polydium\$farShineLayers")
    private val SHINE_RENDERERS = arrayOf(
        "com.bloom.client.experimental.render.ShineStarRenderer", "com.bloom.client.experimental.render.ShineNightSkyNoiseRenderer",
        "com.bloom.client.experimental.render.ShineWorldHazeMesh", "com.bloom.client.experimental.render.ProceduralCloudVeilRenderer"
    )
    private val SHINE_SHADERS = MOD_SHADERS.keys.filter { it.startsWith("shine:") }
    private var shineHooked: Boolean? = null
    @Volatile private var shineShadersPatched = false
    *///?}
    //? if >= 1.21.11 && < 26.2
    /*private var farDebugQuads: RenderType? = null*/

    init {
        // These classes load on their first draw, so their hooks could not be checked before deferring the sky
        if (NUIT) {
            preload("me.flashyreese.mods.nuit.render.NuitRenderBackend")
            //? if >= 26.3
            preload("me.flashyreese.mods.nuit.SkyboxManager\$1")
        }
        if (CIRRUS) {
            preload("com.jvn.cirrus.client.render.CirrusVertexBuffer")
        }
    }

    private val FAR = IdentityHashMap<RenderPipeline, RenderPipeline>()
    private val FAR_DEPTH_WRITE = IdentityHashMap<RenderPipeline, RenderPipeline>()
    const val OVERFLOW_SKY_SHADER = "overflowanimations:shaders/core/legacy_sky.vsh"
    private const val OVERFLOW_SKY_POSITION = "gl_Position = ProjMat * eye;"

    object Pipelines {
        //? if >= 26.2 {
        @JvmField internal val BEHIND_TERRAIN = DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)

        @JvmField val SKY: RenderPipeline = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            //? if >= 26.3 {
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            //?} else {
            /*.withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            *///?}
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/sky_far"))
            .withVertexShader("core/sky")
            .withFragmentShader("core/sky")
            .withShaderDefine(DEFINE)
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_FAN)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(BEHIND_TERRAIN)
            .build()

        @JvmField val SUNRISE_SUNSET: RenderPipeline = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            //? if >= 26.3 {
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            //?} else {
            /*.withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            *///?}
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/sunrise_sunset_far"))
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withShaderDefine(DEFINE)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_FAN)
            .withDepthStencilState(BEHIND_TERRAIN)
            .build()

        @JvmField val STARS: RenderPipeline = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            //? if >= 26.3 {
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            //?} else {
            /*.withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            *///?}
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/stars_far"))
            .withVertexShader("core/stars")
            .withFragmentShader("core/stars")
            .withShaderDefine(DEFINE)
            .withColorTargetState(ColorTargetState(BlendFunction.OVERLAY))
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(BEHIND_TERRAIN)
            .build()

        @JvmField val CELESTIAL: RenderPipeline = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            //? if >= 26.3 {
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            //?} else {
            /*.withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            *///?}
            .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/celestial_far"))
            .withVertexShader("core/position_tex")
            .withFragmentShader("core/position_tex")
            .withShaderDefine(DEFINE)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState(BlendFunction.OVERLAY))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(BEHIND_TERRAIN)
            .build()

        @JvmField val SUN: RenderPipeline = copy(CELESTIAL, "_sun", EXACT_DEFINE, false)
        //?} else {
        /*@JvmField val SKY: RenderPipeline = far("sky_far", "sky", DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLE_FAN)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .build()

        @JvmField val SUNRISE_SUNSET: RenderPipeline = far("sunrise_sunset_far", "position_color", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLE_FAN)
            /^? if >= 26.1 {^/.withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))/^?} else {^//^.withBlend(BlendFunction.TRANSLUCENT)^//^?}^/
            .build()

        @JvmField val STARS: RenderPipeline = far("stars_far", "stars", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS)
            /^? if >= 26.1 {^/.withColorTargetState(ColorTargetState(BlendFunction.OVERLAY))/^?} else {^//^.withBlend(BlendFunction.OVERLAY)^//^?}^/
            .build()

        @JvmField val CELESTIAL: RenderPipeline = far("celestial_far", "position_tex", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            .withSampler("Sampler0")
            /^? if >= 26.1 {^/.withColorTargetState(ColorTargetState(BlendFunction.OVERLAY))/^?} else {^//^.withBlend(BlendFunction.OVERLAY)^//^?}^/
            .build()

        @JvmField val SUN: RenderPipeline = copy(CELESTIAL, "_sun", EXACT_DEFINE, false)

        @JvmStatic private fun far(name: String, shader: String, format: VertexFormat, mode: VertexFormat.Mode): RenderPipeline.Builder {
            return RenderPipeline.builder()
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/$name"))
                .withVertexShader("core/$shader")
                .withFragmentShader("core/$shader")
                .withShaderDefine(DEFINE)
                .withVertexFormat(format, mode)
                /^? if >= 26.1 {^/.withDepthStencilState(DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))/^?} else {^//^.withDepthWrite(false)^//^?}^/
        }
        *///?}
    }

    //? if >= 26.4 {
    private var deferredSky: Operation<Void>? = null
    private var deferredRenderer: SkyRenderer? = null
    private var deferredState: SkyRenderState? = null
    private var deferredFogColor: Vector4f? = null
    private var hostPass: RenderPass? = null
    private var holdLayers = false

    //?} else if >= 26.3 {
    /*private var deferredSky: Operation<Void>? = null
    private var deferredRenderer: SkyRenderer? = null
    private var deferredFog: GpuBufferSlice? = null
    private var deferredState: SkyRenderState? = null
    private var hostPass: RenderPass? = null
    private var loggedForeignTarget = false
    private val AFTER_SKY: MutableList<Runnable> = ArrayList()
    *///?} else {
    /*private var deferredSky: Runnable? = null
    *///?}
    private var drawing = false
    private var drawingSun = false
    private var blockDefer = false

    @JvmStatic private fun preload(className: String) {
        try {
            Class.forName(className, false, SkyFarPlane::class.java.classLoader)
        } catch (ignored: ClassNotFoundException) {
            // the optional class isn't there, so its integration stays off
        }
    }

    @JvmStatic private fun nuitActiveSkyboxes(): MethodHandle? {
        try {
            val manager = Class.forName("me.flashyreese.mods.nuit.SkyboxManager", false, SkyFarPlane::class.java.classLoader)
            val lookup = MethodHandles.publicLookup()
            return MethodHandles.filterReturnValue(
                lookup.findStatic(manager, "getInstance", MethodType.methodType(manager)),
                lookup.findVirtual(manager, "getActiveSkyboxes", MethodType.methodType(List::class.java)))
        } catch (ignored: ReflectiveOperationException) {
            return null
        }
    }

    @JvmStatic private fun overflowSkyOptions(): Array<MethodHandle>? {
        try {
            val loader = SkyFarPlane::class.java.classLoader
            val mod = Class.forName("org.polyfrost.overflowanimations.OverflowAnimations", false, loader)
            val config = Class.forName("org.polyfrost.overflowanimations.config.OverflowAnimationsConfig", false, loader)
            val other = Class.forName("org.polyfrost.overflowanimations.config.category.OtherConfigCategory", false, loader)
            val lookup = MethodHandles.publicLookup()
            val otherCategory = MethodHandles.filterReturnValue(
                lookup.findStatic(config, "instance", MethodType.methodType(config)),
                lookup.findGetter(config, "other", other))
            return Array(OVERFLOW_UNHOOKED_SKY.size + 1) { i ->
                if (i == 0) lookup.findStatic(mod, "isEnabled", MethodType.methodType(Boolean::class.java))
                else MethodHandles.filterReturnValue(otherCategory, lookup.findGetter(other, OVERFLOW_UNHOOKED_SKY[i - 1], Boolean::class.java))
            }
        } catch (ignored: ReflectiveOperationException) {
            return null
        }
    }

    @JvmStatic private fun versefallSkyActive(): MethodHandle? {
        try {
            val sky = Class.forName("com.spotifyclient.render.fx.SkyFx", false, SkyFarPlane::class.java.classLoader)
            return MethodHandles.publicLookup().findStatic(sky, "active", MethodType.methodType(Boolean::class.java))
        } catch (ignored: ReflectiveOperationException) {
            return null
        }
    }

    @JvmStatic private fun versefallSkyOverTerrain(): Boolean {
        if (!VERSEFALL) {
            return false
        }
        if (VERSEFALL_SKY_ACTIVE == null) {
            return true
        }
        try {
            return VERSEFALL_SKY_ACTIVE.invokeExact() as Boolean
        } catch (ignored: Throwable) {
            return true
        }
    }

    @JvmStatic private fun overflowSkyOverTerrain(): Boolean {
        if (!OVERFLOW) {
            return false
        }
        if (OVERFLOW_SKY_OPTIONS == null) {
            return true
        }
        try {
            if (!(OVERFLOW_SKY_OPTIONS[0].invokeExact() as Boolean)) {
                return false
            }
            for (i in 1 until OVERFLOW_SKY_OPTIONS.size) {
                if (OVERFLOW_SKY_OPTIONS[i].invokeExact() as Boolean) {
                    return true
                }
            }
            return false
        } catch (ignored: Throwable) {
            return true
        }
    }

    @JvmStatic private fun nuitBuiltInSkyboxes(): Boolean {
        if (NUIT_ACTIVE_SKYBOXES == null) {
            return false
        }
        try {
            for (skybox in NUIT_ACTIVE_SKYBOXES.invoke().uncheckedCast<List<Any>>()) {
                if (!skybox.javaClass.name.startsWith("me.flashyreese.mods.nuit.skybox.")) {
                    return false
                }
            }
            return true
        } catch (ignored: Throwable) {
            return false
        }
    }

    @JvmStatic fun far(pipeline: RenderPipeline): RenderPipeline = FAR.computeIfAbsent(pipeline) { source -> copy(source, "_polydium_far", DEFINE, false) }

    //? if >= 1.21.11 && < 26.2 {
    /*@JvmStatic fun farDebugQuads(): RenderType? {
        if (farDebugQuads == null) {
            farDebugQuads = RenderType.create("polydium_far_debug_quads", RenderSetup.builder(far(RenderPipelines.DEBUG_QUADS)).sortOnUpload().createRenderSetup())
        }
        return farDebugQuads
    }
    *///?}

    @JvmStatic fun farKeepingDepthWrite(pipeline: RenderPipeline): RenderPipeline {
        //? if >= 26.1 {
        val depth = pipeline.depthStencilState
        val writesDepth = depth != null && depth.writeDepth()
        //?} else
        /*val writesDepth = pipeline.isWriteDepth*/
        return if (writesDepth) FAR_DEPTH_WRITE.computeIfAbsent(pipeline) { source -> copy(source, "_polydium_far_depth", DEFINE, true) } else far(pipeline)
    }

    //? if >= 26.2 {
    @JvmStatic internal fun copy(source: RenderPipeline, suffix: String, define: String, keepDepth: Boolean): RenderPipeline {
        val builder = RenderPipeline.builder()
            .withLocation(source.location.withSuffix(suffix))
            //? if >= 26.3 {
            .withVertexShader(source.shaders.getValue(ShaderType.VERTEX))
            .withFragmentShader(source.shaders.getValue(ShaderType.FRAGMENT))
            .withColorTargetState(source.colorTargetStates.first() ?: ColorTargetState.DEFAULT)
            //?} else {
            /*.withVertexShader(source.vertexShader)
            .withFragmentShader(source.fragmentShader)
            .withColorTargetState(source.colorTargetState ?: ColorTargetState.DEFAULT)
            *///?}
            .withShaderDefine(define)
            .withPrimitiveTopology(source.primitiveTopology)
            .withPolygonMode(source.polygonMode)
            .withCull(source.isCull)
            .withDepthStencilState(source.depthStencilState.takeIf { keepDepth } ?: Pipelines.BEHIND_TERRAIN)
        source.getVertexFormatBinding(0)?.let { builder.withVertexBinding(0, it) }
        source.bindGroupLayouts.forEach(builder::withBindGroupLayout)
        source.shaderDefines.flags().forEach(builder::withShaderDefine)
        return builder.build()
    }
    //?} else {
    /*@JvmStatic internal fun copy(source: RenderPipeline, suffix: String, define: String, keepDepth: Boolean): RenderPipeline {
        return RenderPipeline.builder(RenderPipeline.Snippet(
                Optional.of(source.vertexShader),
                Optional.of(source.fragmentShader),
                Optional.of(source.shaderDefines),
                Optional.of(source.samplers),
                Optional.of(source.uniforms),
                /^? if >= 26.1 {^/
                Optional.of(source.colorTargetState),
                Optional.of(if (keepDepth) source.depthStencilState ?: error("${source.location} has no depth state") else DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)),
                Optional.of(source.polygonMode),
                Optional.of(source.isCull),
                /^?} else {^/
                /^source.blendFunction,
                Optional.of(if (keepDepth) source.depthTestFunction else DepthTestFunction.LEQUAL_DEPTH_TEST),
                Optional.of(source.polygonMode),
                Optional.of(source.isCull),
                Optional.of(source.isWriteColor),
                Optional.of(source.isWriteAlpha),
                Optional.of(keepDepth && source.isWriteDepth),
                Optional.of(source.colorLogic),
                ^//^?}^/
                Optional.of(source.vertexFormat),
                Optional.of(source.vertexFormatMode)))
            .withLocation(source.location.withSuffix(suffix))
            .withShaderDefine(define)
            .build()
    }
    *///?}

    @JvmStatic private fun position(id: String): String? {
        if (SHADERS.contains(id) || SKYBOXIFY_SHADER == id || POSITION_TEX_COLOR_SHADER == id) {
            return POSITION
        }
        if (OVERFLOW_SKY_SHADER == id) {
            return OVERFLOW_SKY_POSITION
        }
        //? if >= 26.4 {
        if (SKY_OCCLUDER_SHADER == id) {
            return SKY_OCCLUDER_POSITION
        }
        //?}
        return MOD_SHADERS[id]
    }

    @JvmStatic fun isPatched(id: String): Boolean = PATCHED.contains(id)

    @JvmStatic private fun allHooked(hooks: Array<String>): Boolean {
        for (hook in hooks) {
            if (!PolydiumMixinPlugin.farSkyHooked(hook)) {
                return false
            }
        }
        return true
    }

    @JvmStatic private fun allPatched(): Boolean {
        if (SKYBOXIFY && (!PolydiumMixinPlugin.skyboxifyFarSky() || !PATCHED.contains(SKYBOXIFY_SHADER))) {
            return false
        }
        if (NUIT && (!allHooked(NUIT_HOOKS) || !modPatched("nuit:") || !PATCHED.contains(POSITION_TEX_COLOR_SHADER) || !nuitBuiltInSkyboxes())) {
            return false
        }
        if (CIRRUS && (!allHooked(CIRRUS_HOOKS) || !modPatched("cirrus:"))) {
            return false
        }
        if (ATMOSPHERICS && !atmosphericsPatched()) {
            return false
        }
        //? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3 {
        /*if (SHINE && !shinePatched()) {
            return false
        }
        *///?}
        if (VOXY_CLAMP && !voxyClampPatched) {
            return false
        }
        if (!DhLodDepth.ready()) {
            return false
        }
        //? if >= 26.4 {
        if (!PATCHED.contains(SKY_OCCLUDER_SHADER)) {
            return false
        }
        //?}
        return PATCHED.containsAll(SHADERS)
    }

    //? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3 {
    /*@JvmStatic private fun shinePatched(): Boolean {
        if (shineHooked == null) {
            SHINE_RENDERERS.forEach(::preload)
            shineHooked = allHooked(SHINE_HOOKS)
        }
        return shineHooked == true && shineShadersPatched
    }

    @JvmStatic private fun shineShaderPatched(id: String) {
        if (SHINE && id.startsWith("shine:")) {
            shineShadersPatched = PATCHED.containsAll(SHINE_SHADERS)
        }
    }

    *///?}
    @JvmStatic private fun atmosphericsPatched(): Boolean {
        if (atmosphericsHooked == null) {
            //? if >= 26.3
            loadClass(ATMOSPHERICS_COMETS)
            //? if >= 26.1 && < 26.2 {
            /*atmosphericsHooked = allHooked(AMBIENTFOG_HOOKS)
                || (allHooked(ATMOSPHERICS_HOOKS) && (!atmosphericsColoredStars() || PolydiumMixinPlugin.farSkyHooked(ATMOSPHERICS_STARS_HOOK)))
            *///?} else
            atmosphericsHooked = allHooked(ATMOSPHERICS_HOOKS)
        }
        //? if >= 26.3 {
        return atmosphericsHooked == true && modPatched("atmospherics:") && PATCHED.contains(POSITION_TEX_COLOR_SHADER)
        //?} else
        /*return atmosphericsHooked == true*/
    }

    //? if >= 26.1 && < 26.2 {
    /*@JvmStatic private fun atmosphericsColoredStars(): Boolean {
        for (method in SkyRenderer::class.java.declaredMethods) {
            if (method.name == "ambientfog\$renderColoredStars") {
                return true
            }
        }
        return false
    }

    *///?}
    @JvmStatic fun patchVoxy(id: String, source: String): String {
        if (!VOXY_CLAMP || VOXY_BLIT_SHADER != id) {
            return source
        }
        voxyClampPatched = source.contains(VOXY_CLAMP_SOURCE)
        return source.replace(VOXY_CLAMP_SOURCE, "CLOSER_SIGN*4e-6")
    }

    @JvmStatic private fun modPatched(namespace: String): Boolean {
        for (id in MOD_SHADERS.keys) {
            if (id.startsWith(namespace) && !PATCHED.contains(id)) {
                return false
            }
        }
        return true
    }

    @JvmStatic fun patch(location: Identifier, source: String): String {
        val id = location.toString()
        var position: String? = position(id)
        if (position == null) {
            return source
        }
        if (SKY_SHADER == id && !source.contains(position)) {
            position = ATMOSPHERICS_SKY_POSITION
        }
        if (!source.contains(position)) {
            PATCHED.remove(id)
            //? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3
            /*shineShaderPatched(id)*/
            return source
        }
        PATCHED.add(id)
        //? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3
        /*shineShaderPatched(id)*/
        val mask = CIRRUS_MASK_SHADER == id
        //? if >= 26.3 {
        return source.replace(position, position +
            "\n#ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE" + depth(if (mask) "5e-7 * gl_Position.w" else "1e-6 * gl_Position.w", "0.0") +
            "\n#else" + depth(if (mask) "(1e-6 - 1.0) * gl_Position.w" else "(2e-6 - 1.0) * gl_Position.w", "-gl_Position.w") +
            "\n#endif")
        //?} else if >= 26.2 {
        /*val zeroToOne = RenderSystem.getDevice().deviceInfo.isZZeroToOne
        return source.replace(position, position + (if (zeroToOne)
            depth(if (mask) "5e-7 * gl_Position.w" else "1e-6 * gl_Position.w", "0.0")
            else depth(if (mask) "(1e-6 - 1.0) * gl_Position.w" else "(2e-6 - 1.0) * gl_Position.w", "-gl_Position.w")))
        *///?} else {
        /*return source.replace(position, "$position${depth(if (mask) "(1.0 - 1e-6) * gl_Position.w" else "(1.0 - 2e-6) * gl_Position.w", "gl_Position.w")}")
        *///?}
    }

    @JvmStatic private fun depth(far: String, exact: String): String = "\n#ifdef $DEFINE\n    gl_Position.z = ${if (CIRRUS) far else exact};\n#endif\n#ifdef $EXACT_DEFINE\n    gl_Position.z = $exact;\n#endif"

    @JvmStatic fun blockNextDefer() {
        blockDefer = true
    }

    @JvmStatic fun canDefer(state: SkyRenderState, improvedTransparency: Boolean): Boolean = canDefer(state.skybox == DimensionType.Skybox.OVERWORLD, improvedTransparency)

    @JvmStatic private fun canDefer(overworld: Boolean, improvedTransparency: Boolean): Boolean {
        val blocked = blockDefer
        blockDefer = false
        return !blocked
            && overworld
            && !IrisShaders.packInUse()
            && !improvedTransparency
            && !SKY_MOD
            && !overflowSkyOverTerrain()
            && !versefallSkyOverTerrain()
            && allPatched()
    }

    //? if >= 26.4 {
    @JvmStatic fun defer(renderer: SkyRenderer, state: SkyRenderState, fogColor: Vector4f, sky: Operation<Void>) {
        deferredSky = sky
        deferredRenderer = renderer
        deferredState = state
        deferredFogColor = fogColor
        DhLodDepth.skyDeferred()
    }

    @JvmStatic fun hasDeferred(): Boolean = deferredState != null

    @JvmStatic fun skyLayers(layers: Operation<Void>, renderer: SkyRenderer, state: SkyRenderState, pass: RenderPass, fogColor: Vector4f, sky: Operation<Void>) {
        try {
            layers.call(renderer, state, pass, fogColor, sky)
        } finally {
            if (holdLayers) {
                holdLayers = false
                val vanilla = deferredSky
                deferredSky = Operation { args -> layers.call(args[0], args[1], args[2], args[3], vanilla) }
            }
        }
    }

    @JvmStatic fun skyDrawn(deferredBefore: Boolean) {
        holdLayers = !deferredBefore && hasDeferred()
    }

    @JvmStatic fun holdsLayers(): Boolean = holdLayers

    @JvmStatic private fun loadClass(name: String) {
        try {
            Class.forName(name, false, SkyFarPlane::class.java.classLoader)
        } catch (ignored: ClassNotFoundException) {
            // the optional class isn't there, so its integration stays off
        }
    }
    //?} else if >= 26.3 {
    /*@JvmStatic fun defer(renderer: SkyRenderer, fog: GpuBufferSlice, state: SkyRenderState, sky: Operation<Void>) {
        deferredSky = sky
        deferredRenderer = renderer
        deferredFog = fog
        deferredState = state
        AFTER_SKY.clear()
        DhLodDepth.skyDeferred()
    }

    @JvmStatic fun hasDeferred(): Boolean = deferredState != null

    @JvmStatic fun afterSky(layer: Runnable) {
        AFTER_SKY.add(layer)
    }

    @JvmStatic private fun loadClass(name: String) {
        try {
            Class.forName(name, false, SkyFarPlane::class.java.classLoader)
        } catch (ignored: ClassNotFoundException) {
            // the optional class isn't there, so its integration stays off
        }
    }

    @JvmStatic fun drawsIntoMain(renderer: SkyRenderer): Boolean {
        val sky = renderer.renderTarget
        val main = Minecraft.getInstance().gameRenderer.mainRenderTarget()
        if (sky === main || (sky.colorTextureView === main.colorTextureView && sky.depthTextureView === main.depthTextureView)) {
            return true
        }
        if (!loggedForeignTarget) {
            loggedForeignTarget = true
            LoggerFactory.getLogger("polydium/perf").info("Sky draws into {} instead of the main target {}; not deferring it", sky.javaClass.name, main.javaClass.name)
        }
        return false
    }
    *///?} else {
    /*@JvmStatic fun defer(sky: Runnable) {
        deferredSky = sky
        DhLodDepth.skyDeferred()
    }

    @JvmStatic fun hasDeferred(): Boolean = deferredSky != null
    *///?}

    //? if >= 26.3 {
    @JvmStatic fun drawDeferred(host: RenderPass?) {
    //?} else
    //@JvmStatic fun drawDeferred() {
        //? if >= 26.4 {
        val sky = deferredSky
        val renderer = deferredRenderer
        val state = deferredState
        val fogColor = deferredFogColor
        deferredSky = null
        deferredRenderer = null
        deferredState = null
        deferredFogColor = null
        //?} else if >= 26.3 {
        /*val sky = deferredSky
        val renderer = deferredRenderer
        val fog = deferredFog
        val state = deferredState
        deferredSky = null
        deferredRenderer = null
        deferredFog = null
        deferredState = null
        *///?} else {
        /*val sky = deferredSky
        deferredSky = null
        *///?}
        //? if >= 26.3 {
        DhLodDepth.fill(host)
        //?} else
        /*DhLodDepth.fill()*/
        val mainFog = RenderSystem.getShaderFog()
        drawing = true
        //? if >= 26.3
        hostPass = host
        try {
            //? if >= 26.4 {
            sky?.call(renderer, state, host, fogColor)
            //?} else if >= 26.3 {
            /*sky?.call(renderer, fog, state)
            for (layer in AFTER_SKY) {
                layer.run()
            }
            *///?} else {
            /*sky?.run()
            *///?}
        } finally {
            drawing = false
            drawingSun = false
            //? if >= 26.3
            hostPass = null
            //? if >= 26.3 && < 26.4
            /*AFTER_SKY.clear()*/
            if (mainFog != null)
                RenderSystem.setShaderFog(mainFog)
        }
    }

    //? if >= 26.3 {
    @JvmStatic fun hostPass(color: GpuTextureView, depth: GpuTextureView): RenderPass? {
        val host = hostPass
        if (host == null) {
            return null
        }
        val main = Minecraft.getInstance().gameRenderer.mainRenderTarget()
        if (color !== main.colorTextureView || depth !== main.depthTextureView) {
            error("The deferred sky draws into another target than the main pass")
        }
        return host
    }

    @JvmStatic fun isHosting(): Boolean = hostPass != null
    //?}

    @JvmStatic fun isDrawing(): Boolean = drawing

    @JvmStatic fun drawingSun(sun: Boolean) {
        drawingSun = sun
    }

    @JvmStatic fun celestial(): RenderPipeline = if (drawingSun) Pipelines.SUN else Pipelines.CELESTIAL

    //? if >= 26.4 {
    @JvmStatic fun far(element: SkyRenderer.SkyElement, vanilla: RenderPipeline): RenderPipeline {
        return when (element) {
            SkyRenderer.SkyElement.SKY_DISC -> Pipelines.SKY
            SkyRenderer.SkyElement.SUNRISE_SUNSET -> Pipelines.SUNRISE_SUNSET
            SkyRenderer.SkyElement.STARS -> Pipelines.STARS
            SkyRenderer.SkyElement.CELESTIAL -> celestial()
            SkyRenderer.SkyElement.SKY_OCCLUDER -> far(vanilla)
            SkyRenderer.SkyElement.END_SKY -> vanilla
        }
    }
    //?}
}
//?}
