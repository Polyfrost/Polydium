//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 1.21.5 {
//? if < 26.2
/*import com.mojang.blaze3d.shaders.UniformType;*/
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
//?}
import com.mojang.renderpearl.api.pipeline.BlendFunction;
//? if >= 26.1 {
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
//?}
//? if < 26.1
/*import com.mojang.blaze3d.platform.DepthTestFunction;*/
//? if >= 26.2
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
//? if >= 26.3
import com.mojang.renderpearl.api.pipeline.ShaderType;
//? if < 26.2
/*import com.mojang.blaze3d.vertex.VertexFormat;*/
import net.fabricmc.loader.api.FabricLoader;
//? if >= 26.2
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.SkyRenderer;
//? if >= 1.21.11 && < 26.2 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
*///?}
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.SkyRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.SkyRenderState;
*///?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.dimension.DimensionType;
//? if >= 26.4
import org.joml.Vector4f;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
//? if >= 1.21.11 && < 26.2
/*import org.polyfrost.polydium.mixin.client.perf.RenderTypeInvoker;*/
//? if >= 26.3 && < 26.4 {
/*import org.polyfrost.polydium.mixin.client.perf.SkyRendererAccessor;
import org.slf4j.LoggerFactory;
*///?}

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
//? if >= 26.1 && < 26.2
/*import java.lang.reflect.Method;*/
//? if >= 26.3 && < 26.4
/*import java.util.ArrayList;*/
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
//? if < 26.2
/*import java.util.Optional;*/
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@SuppressWarnings("ReferenceEquality") // identity comparison on purpose
public final class SkyFarPlane {
    private static final String DEFINE = "POLYDIUM_FAR_PLANE";
    private static final String EXACT_DEFINE = "POLYDIUM_FAR_PLANE_EXACT";
    private static final String POSITION = "gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);";
    private static final String SKY_SHADER = "minecraft:shaders/core/sky.vsh";
    private static final String ATMOSPHERICS_SKY_POSITION = "gl_Position = ProjMat * ModelViewMat * vec4(clampedPosition, 1.0);";
    private static final String CIRRUS_POSITION = "gl_Position = clipPosition;";
    private static final Set<String> SHADERS = Set.of(SKY_SHADER, "minecraft:shaders/core/stars.vsh", "minecraft:shaders/core/position_color.vsh", "minecraft:shaders/core/position_tex.vsh");
    private static final String POSITION_TEX_COLOR_SHADER = "minecraft:shaders/core/position_tex_color.vsh";
    private static final String CIRRUS_MASK_SHADER = "cirrus:shaders/core/cirrus_cloud_mask.vsh";
    //? if >= 26.4 {
    private static final String SKY_OCCLUDER_SHADER = "minecraft:shaders/core/sky_occluder.vsh";
    private static final String SKY_OCCLUDER_POSITION = "gl_Position = vec4(position, NEAR_PLANE_DEPTH, 1.0);";
    //?}
    private static final Map<String, String> MOD_SHADERS = Map.of(
            "nuit:shaders/core/mono_color_skybox.vsh", POSITION,
            "nuit:shaders/core/textured_skybox.vsh", POSITION,
            "nuit:shaders/core/multi_textured_skybox.vsh", POSITION,
            "cirrus:shaders/core/cirrus_aurora.vsh", CIRRUS_POSITION,
            CIRRUS_MASK_SHADER, CIRRUS_POSITION,
            "cirrus:shaders/core/cirrus_lightning_sky.vsh", CIRRUS_POSITION,
            "cirrus:shaders/core/cirrus_milky_way.vsh", CIRRUS_POSITION,
            "cirrus:shaders/core/cirrus_stars.vsh", "gl_Position = ProjMat * ModelViewMat * vec4(expandedPosition, 1.0);",
            "atmospherics:shaders/core/atmospherics_smooth_sky.vsh", POSITION,
            "atmospherics:shaders/core/colored_stars.vsh", POSITION
    );
    private static final Set<String> PATCHED = ConcurrentHashMap.newKeySet();
    private static final boolean SKYBOXIFY = FabricLoader.getInstance().isModLoaded("skyboxify");
    private static final String SKYBOXIFY_SHADER = "skyboxify:shaders/core/custom_skybox.vsh";
    private static final boolean NUIT = FabricLoader.getInstance().isModLoaded("nuit");
    private static final boolean CIRRUS = FabricLoader.getInstance().isModLoaded("cirrus");
    private static final MethodHandle NUIT_ACTIVE_SKYBOXES = NUIT ? nuitActiveSkyboxes() : null;
    private static final boolean OVERFLOW = FabricLoader.getInstance().isModLoaded("overflowanimations");
    private static final String[] OVERFLOW_UNHOOKED_SKY = {"planarSkyFog"};
    private static final MethodHandle[] OVERFLOW_SKY_OPTIONS = OVERFLOW ? overflowSkyOptions() : null;
    private static final boolean VERSEFALL = FabricLoader.getInstance().isModLoaded("spotify_mod");
    private static final MethodHandle VERSEFALL_SKY_ACTIVE = VERSEFALL ? versefallSkyActive() : null;
    private static final boolean SKY_MOD = Stream.of("optiboxes", "vitrail", "immersivevfx").anyMatch(FabricLoader.getInstance()::isModLoaded);
    private static final boolean VOXY_CLAMP = CIRRUS && !SKY_MOD && FabricLoader.getInstance().isModLoaded("voxy");
    private static final String VOXY_BLIT_SHADER = "voxy:post/blit_texture_depth_cutout.frag";
    private static final String VOXY_CLAMP_SOURCE = "CLOSER_SIGN*(2.0f/((1<<24)-1))";
    private static volatile boolean voxyClampPatched;
    //? if >= 26.3 {
    private static final String[] NUIT_HOOKS = {"polydium$farNuitBackendPipeline", "polydium$farNuitDiscPipeline", "polydium$hostNuitPass", "polydium$keepNuitHostOpen"};
    //?} else
    /*private static final String[] NUIT_HOOKS = {"polydium$farNuitBackendPipeline"};*/
    private static final String[] CIRRUS_HOOKS = {"polydium$farCirrusPipeline", "polydium$keepCirrusDepth"};
    private static final boolean ATMOSPHERICS = FabricLoader.getInstance().isModLoaded("atmospherics");
    //? if >= 26.4 {
    private static final String[] ATMOSPHERICS_HOOKS = {
            "polydium$farAtmosphericsPipeline", "polydium$farAtmosphericsDome", "polydium$farAtmosphericsColoredStars",
            "polydium$deferAtmosphericsSkyLayers", "polydium$holdAtmosphericsHaze", "polydium$holdAtmosphericsComets", "polydium$farAtmosphericsCometPipeline"
    };
    private static final String ATMOSPHERICS_COMETS = "com.beash.atmospherics.render.TexturedComets";
    //?} else if >= 26.3 {
    /*private static final String[] ATMOSPHERICS_HOOKS = {
        "polydium$farAtmosphericsPipeline", "polydium$farAtmosphericsDome", "polydium$farAtmosphericsColoredStars",
        "polydium$deferAtmosphericsHaze", "polydium$deferAtmosphericsComets", "polydium$hostAtmosphericsHaze", "polydium$keepAtmosphericsHazeHost",
        "polydium$farAtmosphericsCometPipeline", "polydium$hostAtmosphericsComets", "polydium$keepAtmosphericsCometsHost"
    };
    private static final String ATMOSPHERICS_COMETS = "com.beash.atmospherics.render.TexturedComets";
    *///?} else if >= 26.2 {
    /*private static final String[] ATMOSPHERICS_HOOKS = {"polydium$farAtmosphericsPipeline"};
    *///?} else if >= 26.1 {
    /*private static final String[] ATMOSPHERICS_HOOKS = {"polydium$farAtmosphericsHaze", "polydium$farAtmosphericsComets"};
    private static final String[] AMBIENTFOG_HOOKS = {"polydium$farAmbientfogHaze", "polydium$farAmbientfogComets", "polydium$farAtmosphericsCelestial"};
    private static final String ATMOSPHERICS_STARS_HOOK = "polydium$farAtmosphericsStars";
    *///?} else
    /*private static final String[] ATMOSPHERICS_HOOKS = {"polydium$farAtmosphericsHaze", "polydium$farAtmosphericsComets", "polydium$farAtmosphericsStars"};*/
    private static Boolean atmosphericsHooked;
    //? if >= 1.21.11 && < 26.2
    /*private static RenderType farDebugQuads;*/

    static {
        // These classes load on their first draw, so their hooks could not be checked before deferring the sky
        if (NUIT) {
            preload("me.flashyreese.mods.nuit.render.NuitRenderBackend");
            //? if >= 26.3
            preload("me.flashyreese.mods.nuit.SkyboxManager$1");
        }
        if (CIRRUS) {
            preload("com.jvn.cirrus.client.render.CirrusVertexBuffer");
        }
    }

    private static final IdentityHashMap<RenderPipeline, RenderPipeline> FAR = new IdentityHashMap<>();
    private static final IdentityHashMap<RenderPipeline, RenderPipeline> FAR_DEPTH_WRITE = new IdentityHashMap<>();
    public static final String OVERFLOW_SKY_SHADER = "overflowanimations:shaders/core/legacy_sky.vsh";
    private static final String OVERFLOW_SKY_POSITION = "gl_Position = ProjMat * eye;";

    public static final class Pipelines {
        //? if >= 26.2 {
        private static final DepthStencilState BEHIND_TERRAIN = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);

        public static final RenderPipeline SKY = RenderPipeline.builder()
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
                .build();

        public static final RenderPipeline SUNRISE_SUNSET = RenderPipeline.builder()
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
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_FAN)
                .withDepthStencilState(BEHIND_TERRAIN)
                .build();

        public static final RenderPipeline STARS = RenderPipeline.builder()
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
                .withColorTargetState(new ColorTargetState(BlendFunction.OVERLAY))
                .withVertexBinding(0, DefaultVertexFormat.POSITION)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(BEHIND_TERRAIN)
                .build();

        public static final RenderPipeline CELESTIAL = RenderPipeline.builder()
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
                .withColorTargetState(new ColorTargetState(BlendFunction.OVERLAY))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(BEHIND_TERRAIN)
                .build();

        public static final RenderPipeline SUN = copy(CELESTIAL, "_sun", EXACT_DEFINE, false);
        //?} else {
        /*public static final RenderPipeline SKY = far("sky_far", "sky", DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLE_FAN)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .build();

        public static final RenderPipeline SUNRISE_SUNSET = far("sunrise_sunset_far", "position_color", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLE_FAN)
            /^? if >= 26.1 {^/.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))/^?} else {^//^.withBlend(BlendFunction.TRANSLUCENT)^//^?}^/
            .build();

        public static final RenderPipeline STARS = far("stars_far", "stars", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS)
            /^? if >= 26.1 {^/.withColorTargetState(new ColorTargetState(BlendFunction.OVERLAY))/^?} else {^//^.withBlend(BlendFunction.OVERLAY)^//^?}^/
            .build();

        public static final RenderPipeline CELESTIAL = far("celestial_far", "position_tex", DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            .withSampler("Sampler0")
            /^? if >= 26.1 {^/.withColorTargetState(new ColorTargetState(BlendFunction.OVERLAY))/^?} else {^//^.withBlend(BlendFunction.OVERLAY)^//^?}^/
            .build();

        public static final RenderPipeline SUN = copy(CELESTIAL, "_sun", EXACT_DEFINE, false);

        private static RenderPipeline.Builder far(String name, String shader, VertexFormat format, VertexFormat.Mode mode) {
            return RenderPipeline.builder()
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/" + name))
                .withVertexShader("core/" + shader)
                .withFragmentShader("core/" + shader)
                .withShaderDefine(DEFINE)
                .withVertexFormat(format, mode)
                /^? if >= 26.1 {^/.withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))/^?} else {^//^.withDepthWrite(false)^//^?}^/;
        }
        *///?}

        private Pipelines() {
        }
    }

    //? if >= 26.4 {
    private static Operation<Void> deferredSky;
    private static SkyRenderer deferredRenderer;
    private static SkyRenderState deferredState;
    private static Vector4f deferredFogColor;
    private static RenderPass hostPass;
    private static boolean holdLayers;
    //?} else if >= 26.3 {
    /*private static Operation<Void> deferredSky;
    private static SkyRenderer deferredRenderer;
    private static GpuBufferSlice deferredFog;
    private static SkyRenderState deferredState;
    private static RenderPass hostPass;
    private static boolean loggedForeignTarget;
    private static final List<Runnable> AFTER_SKY = new ArrayList<>();
    *///?} else {
    /*private static Runnable deferredSky;
    *///?}
    private static boolean drawing;
    private static boolean drawingSun;
    private static boolean blockDefer;

    private SkyFarPlane() {
    }

    private static void preload(String className) {
        try {
            Class.forName(className, false, SkyFarPlane.class.getClassLoader());
        } catch (ClassNotFoundException ignored) {
            // the optional class isn't there, so its integration stays off
        }
    }

    private static MethodHandle nuitActiveSkyboxes() {
        try {
            Class<?> manager = Class.forName("me.flashyreese.mods.nuit.SkyboxManager", false, SkyFarPlane.class.getClassLoader());
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            return MethodHandles.filterReturnValue(
                    lookup.findStatic(manager, "getInstance", MethodType.methodType(manager)),
                    lookup.findVirtual(manager, "getActiveSkyboxes", MethodType.methodType(List.class)));
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static MethodHandle[] overflowSkyOptions() {
        try {
            ClassLoader loader = SkyFarPlane.class.getClassLoader();
            Class<?> mod = Class.forName("org.polyfrost.overflowanimations.OverflowAnimations", false, loader);
            Class<?> config = Class.forName("org.polyfrost.overflowanimations.config.OverflowAnimationsConfig", false, loader);
            Class<?> other = Class.forName("org.polyfrost.overflowanimations.config.category.OtherConfigCategory", false, loader);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle otherCategory = MethodHandles.filterReturnValue(
                    lookup.findStatic(config, "instance", MethodType.methodType(config)),
                    lookup.findGetter(config, "other", other));
            MethodHandle[] handles = new MethodHandle[OVERFLOW_UNHOOKED_SKY.length + 1];
            handles[0] = lookup.findStatic(mod, "isEnabled", MethodType.methodType(boolean.class));
            for (int i = 0; i < OVERFLOW_UNHOOKED_SKY.length; i++) {
                handles[i + 1] = MethodHandles.filterReturnValue(otherCategory, lookup.findGetter(other, OVERFLOW_UNHOOKED_SKY[i], boolean.class));
            }
            return handles;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static MethodHandle versefallSkyActive() {
        try {
            Class<?> sky = Class.forName("com.spotifyclient.render.fx.SkyFx", false, SkyFarPlane.class.getClassLoader());
            return MethodHandles.publicLookup().findStatic(sky, "active", MethodType.methodType(boolean.class));
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static boolean versefallSkyOverTerrain() {
        if (!VERSEFALL) {
            return false;
        }
        if (VERSEFALL_SKY_ACTIVE == null) {
            return true;
        }
        try {
            return (boolean) VERSEFALL_SKY_ACTIVE.invokeExact();
        } catch (Throwable e) {
            return true;
        }
    }

    private static boolean overflowSkyOverTerrain() {
        if (!OVERFLOW) {
            return false;
        }
        if (OVERFLOW_SKY_OPTIONS == null) {
            return true;
        }
        try {
            if (!(boolean) OVERFLOW_SKY_OPTIONS[0].invokeExact()) {
                return false;
            }
            for (int i = 1; i < OVERFLOW_SKY_OPTIONS.length; i++) {
                if ((boolean) OVERFLOW_SKY_OPTIONS[i].invokeExact()) {
                    return true;
                }
            }
            return false;
        } catch (Throwable e) {
            return true;
        }
    }

    private static boolean nuitBuiltInSkyboxes() {
        if (NUIT_ACTIVE_SKYBOXES == null) {
            return false;
        }
        try {
            for (Object skybox : (List<?>) NUIT_ACTIVE_SKYBOXES.invoke()) {
                if (!skybox.getClass().getName().startsWith("me.flashyreese.mods.nuit.skybox.")) {
                    return false;
                }
            }
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    public static RenderPipeline far(RenderPipeline pipeline) {
        return FAR.computeIfAbsent(pipeline, source -> copy(source, "_polydium_far", DEFINE, false));
    }

    //? if >= 1.21.11 && < 26.2 {
    /*public static RenderType farDebugQuads() {
        if (farDebugQuads == null) {
            farDebugQuads = RenderTypeInvoker.polydium$create("polydium_far_debug_quads", RenderSetup.builder(far(RenderPipelines.DEBUG_QUADS)).sortOnUpload().createRenderSetup());
        }
        return farDebugQuads;
    }
    *///?}

    public static RenderPipeline farKeepingDepthWrite(RenderPipeline pipeline) {
        //? if >= 26.1 {
        boolean writesDepth = pipeline.getDepthStencilState() != null && pipeline.getDepthStencilState().writeDepth();
        //?} else
        /*boolean writesDepth = pipeline.isWriteDepth();*/
        return writesDepth ? FAR_DEPTH_WRITE.computeIfAbsent(pipeline, source -> copy(source, "_polydium_far_depth", DEFINE, true)) : far(pipeline);
    }

    //? if >= 26.2 {
    private static RenderPipeline copy(RenderPipeline source, String suffix, String define, boolean keepDepth) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(source.getLocation().withSuffix(suffix))
                //? if >= 26.3 {
                .withVertexShader(source.getShaders().get(ShaderType.VERTEX))
                .withFragmentShader(source.getShaders().get(ShaderType.FRAGMENT))
                .withColorTargetState(source.getColorTargetStates().getFirst())
                //?} else {
                /*.withVertexShader(source.getVertexShader())
                .withFragmentShader(source.getFragmentShader())
                .withColorTargetState(source.getColorTargetState())
                *///?}
                .withShaderDefine(define)
                .withVertexBinding(0, source.getVertexFormatBinding(0))
                .withPrimitiveTopology(source.getPrimitiveTopology())
                .withPolygonMode(source.getPolygonMode())
                .withCull(source.isCull())
                .withDepthStencilState(keepDepth ? source.getDepthStencilState() : Pipelines.BEHIND_TERRAIN);
        source.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        source.getShaderDefines().flags().forEach(builder::withShaderDefine);
        return builder.build();
    }
    //?} else {
    /*private static RenderPipeline copy(RenderPipeline source, String suffix, String define, boolean keepDepth) {
        return RenderPipeline.builder(new RenderPipeline.Snippet(
                Optional.of(source.getVertexShader()),
                Optional.of(source.getFragmentShader()),
                Optional.of(source.getShaderDefines()),
                Optional.of(source.getSamplers()),
                Optional.of(source.getUniforms()),
                /^? if >= 26.1 {^/
                Optional.of(source.getColorTargetState()),
                Optional.of(keepDepth ? source.getDepthStencilState() : new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)),
                Optional.of(source.getPolygonMode()),
                Optional.of(source.isCull()),
                /^?} else {^/
                /^source.getBlendFunction(),
                Optional.of(keepDepth ? source.getDepthTestFunction() : DepthTestFunction.LEQUAL_DEPTH_TEST),
                Optional.of(source.getPolygonMode()),
                Optional.of(source.isCull()),
                Optional.of(source.isWriteColor()),
                Optional.of(source.isWriteAlpha()),
                Optional.of(keepDepth && source.isWriteDepth()),
                Optional.of(source.getColorLogic()),
                ^//^?}^/
                Optional.of(source.getVertexFormat()),
                Optional.of(source.getVertexFormatMode())))
            .withLocation(source.getLocation().withSuffix(suffix))
            .withShaderDefine(define)
            .build();
    }
    *///?}

    private static String position(String id) {
        if (SHADERS.contains(id) || SKYBOXIFY_SHADER.equals(id) || POSITION_TEX_COLOR_SHADER.equals(id)) {
            return POSITION;
        }
        if (OVERFLOW_SKY_SHADER.equals(id)) {
            return OVERFLOW_SKY_POSITION;
        }
        //? if >= 26.4 {
        if (SKY_OCCLUDER_SHADER.equals(id)) {
            return SKY_OCCLUDER_POSITION;
        }
        //?}
        return MOD_SHADERS.get(id);
    }

    public static boolean isPatched(String id) {
        return PATCHED.contains(id);
    }

    private static boolean allPatched() {
        if (SKYBOXIFY && (!PolydiumMixinPlugin.skyboxifyFarSky() || !PATCHED.contains(SKYBOXIFY_SHADER))) {
            return false;
        }
        if (NUIT && (!PolydiumMixinPlugin.farSkyHooked(NUIT_HOOKS) || !modPatched("nuit:") || !PATCHED.contains(POSITION_TEX_COLOR_SHADER) || !nuitBuiltInSkyboxes())) {
            return false;
        }
        if (CIRRUS && (!PolydiumMixinPlugin.farSkyHooked(CIRRUS_HOOKS) || !modPatched("cirrus:"))) {
            return false;
        }
        if (ATMOSPHERICS && !atmosphericsPatched()) {
            return false;
        }
        if (VOXY_CLAMP && !voxyClampPatched) {
            return false;
        }
        if (!DhLodDepth.ready()) {
            return false;
        }
        //? if >= 26.4 {
        if (!PATCHED.contains(SKY_OCCLUDER_SHADER)) {
            return false;
        }
        //?}
        return PATCHED.containsAll(SHADERS);
    }

    private static boolean atmosphericsPatched() {
        if (atmosphericsHooked == null) {
            //? if >= 26.3
            loadClass(ATMOSPHERICS_COMETS);
            //? if >= 26.1 && < 26.2 {
            /*atmosphericsHooked = PolydiumMixinPlugin.farSkyHooked(AMBIENTFOG_HOOKS)
                || (PolydiumMixinPlugin.farSkyHooked(ATMOSPHERICS_HOOKS) && (!atmosphericsColoredStars() || PolydiumMixinPlugin.farSkyHooked(ATMOSPHERICS_STARS_HOOK)));
            *///?} else
            atmosphericsHooked = PolydiumMixinPlugin.farSkyHooked(ATMOSPHERICS_HOOKS);
        }
        //? if >= 26.3 {
        return atmosphericsHooked && modPatched("atmospherics:") && PATCHED.contains(POSITION_TEX_COLOR_SHADER);
        //?} else
        /*return atmosphericsHooked;*/
    }

    //? if >= 26.1 && < 26.2 {
    /*private static boolean atmosphericsColoredStars() {
        for (Method method : SkyRenderer.class.getDeclaredMethods()) {
            if (method.getName().equals("ambientfog$renderColoredStars")) {
                return true;
            }
        }
        return false;
    }

    *///?}
    public static String patchVoxy(String id, String source) {
        if (!VOXY_CLAMP || !VOXY_BLIT_SHADER.equals(id)) {
            return source;
        }
        voxyClampPatched = source.contains(VOXY_CLAMP_SOURCE);
        return source.replace(VOXY_CLAMP_SOURCE, "CLOSER_SIGN*4e-6");
    }

    private static boolean modPatched(String namespace) {
        for (String id : MOD_SHADERS.keySet()) {
            if (id.startsWith(namespace) && !PATCHED.contains(id)) {
                return false;
            }
        }
        return true;
    }

    public static String patch(Identifier location, String source) {
        String id = location.toString();
        String position = position(id);
        if (position == null) {
            return source;
        }
        if (SKY_SHADER.equals(id) && !source.contains(position)) {
            position = ATMOSPHERICS_SKY_POSITION;
        }
        if (!source.contains(position)) {
            PATCHED.remove(id);
            return source;
        }
        PATCHED.add(id);
        boolean mask = CIRRUS_MASK_SHADER.equals(id);
        //? if >= 26.3 {
        return source.replace(position, position
                + "\n#ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE" + depth(mask ? "5e-7 * gl_Position.w" : "1e-6 * gl_Position.w", "0.0")
                + "\n#else" + depth(mask ? "(1e-6 - 1.0) * gl_Position.w" : "(2e-6 - 1.0) * gl_Position.w", "-gl_Position.w")
                + "\n#endif");
        //?} else if >= 26.2 {
        /*boolean zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        return source.replace(position, position + (zeroToOne
            ? depth(mask ? "5e-7 * gl_Position.w" : "1e-6 * gl_Position.w", "0.0")
            : depth(mask ? "(1e-6 - 1.0) * gl_Position.w" : "(2e-6 - 1.0) * gl_Position.w", "-gl_Position.w")));
        *///?} else {
        /*return source.replace(position, position + depth(mask ? "(1.0 - 1e-6) * gl_Position.w" : "(1.0 - 2e-6) * gl_Position.w", "gl_Position.w"));
        *///?}
    }

    private static String depth(String far, String exact) {
        return "\n#ifdef " + DEFINE + "\n    gl_Position.z = " + (CIRRUS ? far : exact) + ";\n#endif\n#ifdef " + EXACT_DEFINE + "\n    gl_Position.z = " + exact + ";\n#endif";
    }

    public static void blockNextDefer() {
        blockDefer = true;
    }

    public static boolean canDefer(SkyRenderState state, boolean improvedTransparency) {
        return canDefer(state.skybox == DimensionType.Skybox.OVERWORLD, improvedTransparency);
    }

    private static boolean canDefer(boolean overworld, boolean improvedTransparency) {
        boolean blocked = blockDefer;
        blockDefer = false;
        return !blocked
                && overworld
                && !IrisShaders.packInUse()
                && !improvedTransparency
                && !SKY_MOD
                && !overflowSkyOverTerrain()
                && !versefallSkyOverTerrain()
                && allPatched();
    }

    //? if >= 26.4 {
    public static void defer(SkyRenderer renderer, SkyRenderState state, Vector4f fogColor, Operation<Void> sky) {
        deferredSky = sky;
        deferredRenderer = renderer;
        deferredState = state;
        deferredFogColor = fogColor;
        DhLodDepth.skyDeferred();
    }

    public static boolean hasDeferred() {
        return deferredState != null;
    }

    public static void skyLayers(Operation<Void> layers, SkyRenderer renderer, SkyRenderState state, RenderPass pass, Vector4f fogColor, Operation<Void> sky) {
        boolean deferredBefore = hasDeferred();
        try {
            layers.call(renderer, state, pass, fogColor, (Operation<Void>) args -> {
                sky.call(args);
                holdLayers = !deferredBefore && hasDeferred();
                return null;
            });
        } finally {
            if (holdLayers) {
                holdLayers = false;
                Operation<Void> vanilla = deferredSky;
                deferredSky = args -> layers.call(args[0], args[1], args[2], args[3], vanilla);
            }
        }
    }

    public static boolean holdsLayers() {
        return holdLayers;
    }

    private static void loadClass(String name) {
        try {
            Class.forName(name, false, SkyFarPlane.class.getClassLoader());
        } catch (ClassNotFoundException ignored) {
            // the optional class isn't there, so its integration stays off
        }
    }
    //?} else if >= 26.3 {
    /*public static void defer(SkyRenderer renderer, GpuBufferSlice fog, SkyRenderState state, Operation<Void> sky) {
        deferredSky = sky;
        deferredRenderer = renderer;
        deferredFog = fog;
        deferredState = state;
        AFTER_SKY.clear();
        DhLodDepth.skyDeferred();
    }

    public static boolean hasDeferred() {
        return deferredState != null;
    }

    public static void afterSky(Operation<Void> layer, Object... args) {
        AFTER_SKY.add(() -> layer.call(args));
    }

    private static void loadClass(String name) {
        try {
            Class.forName(name, false, SkyFarPlane.class.getClassLoader());
        } catch (ClassNotFoundException ignored) {
            // the optional class isn't there, so its integration stays off
        }
    }

    public static boolean drawsIntoMain(SkyRenderer renderer) {
        RenderTarget sky = ((SkyRendererAccessor) renderer).polydium$renderTarget();
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (sky == main || (sky.getColorTextureView() == main.getColorTextureView() && sky.getDepthTextureView() == main.getDepthTextureView())) {
            return true;
        }
        if (!loggedForeignTarget) {
            loggedForeignTarget = true;
            LoggerFactory.getLogger("polydium/perf").info("Sky draws into {} instead of the main target {}; not deferring it", sky.getClass().getName(), main.getClass().getName());
        }
        return false;
    }
    *///?} else {
    /*public static void defer(Runnable sky) {
        deferredSky = sky;
        DhLodDepth.skyDeferred();
    }

    public static boolean hasDeferred() {
        return deferredSky != null;
    }
    *///?}

    //? if >= 26.3 {
    public static void drawDeferred(RenderPass host) {
    //?} else
    //public static void drawDeferred() {
        //? if >= 26.4 {
        Operation<Void> sky = deferredSky;
        SkyRenderer renderer = deferredRenderer;
        SkyRenderState state = deferredState;
        Vector4f fogColor = deferredFogColor;
        deferredSky = null;
        deferredRenderer = null;
        deferredState = null;
        deferredFogColor = null;
        //?} else if >= 26.3 {
        /*Operation<Void> sky = deferredSky;
        SkyRenderer renderer = deferredRenderer;
        GpuBufferSlice fog = deferredFog;
        SkyRenderState state = deferredState;
        deferredSky = null;
        deferredRenderer = null;
        deferredFog = null;
        deferredState = null;
        *///?} else {
        /*Runnable sky = deferredSky;
        deferredSky = null;
        *///?}
        //? if >= 26.3 {
        DhLodDepth.fill(host);
        //?} else
        /*DhLodDepth.fill();*/
        var mainFog = RenderSystem.getShaderFog();
        drawing = true;
        //? if >= 26.3
        hostPass = host;
        try {
            //? if >= 26.4 {
            sky.call(renderer, state, host, fogColor);
            //?} else if >= 26.3 {
            /*sky.call(renderer, fog, state);
            for (Runnable layer : AFTER_SKY) {
                layer.run();
            }
            *///?} else {
            /*sky.run();
            *///?}
        } finally {
            drawing = false;
            drawingSun = false;
            //? if >= 26.3
            hostPass = null;
            //? if >= 26.3 && < 26.4
            /*AFTER_SKY.clear();*/
            RenderSystem.setShaderFog(mainFog);
        }
    }

    //? if >= 26.3 {
    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static RenderPass hostPass(GpuTextureView color, GpuTextureView depth) {
        RenderPass host = hostPass;
        if (host == null) {
            return null;
        }
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (color != main.getColorTextureView() || depth != main.getDepthTextureView()) {
            throw new IllegalStateException("The deferred sky draws into another target than the main pass");
        }
        return host;
    }

    public static boolean isHosting() {
        return hostPass != null;
    }
    //?}

    public static boolean isDrawing() {
        return drawing;
    }

    public static void drawingSun(boolean sun) {
        drawingSun = sun;
    }

    public static RenderPipeline celestial() {
        return drawingSun ? Pipelines.SUN : Pipelines.CELESTIAL;
    }

    //? if >= 26.4 {
    public static RenderPipeline far(SkyRenderer.SkyElement element, RenderPipeline vanilla) {
        return switch (element) {
            case SKY_DISC -> Pipelines.SKY;
            case SUNRISE_SUNSET -> Pipelines.SUNRISE_SUNSET;
            case STARS -> Pipelines.STARS;
            case CELESTIAL -> celestial();
            case SKY_OCCLUDER -> far(vanilla);
            case END_SKY -> vanilla;
        };
    }
    //?}
}
//?}
