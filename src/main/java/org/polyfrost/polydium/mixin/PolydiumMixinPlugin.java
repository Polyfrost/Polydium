package org.polyfrost.polydium.mixin;

import org.jspecify.annotations.Nullable;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import com.bawnorton.mixinsquared.adjuster.MixinAnnotationAdjusterRegistrar;
import com.llamalad7.mixinextras.utils.MixinInternals;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import org.polyfrost.mixin.PolyfrostMixinPlugin;
import org.polyfrost.polydium.compat.Mods;
import org.polyfrost.polydium.early.EarlyVulkan;
//? if >= 1.21.11
import org.polyfrost.polydium.early.EarlyVulkanPreLaunch;
import org.polyfrost.polydium.early.LocalRefHoister;
import org.polyfrost.polydium.early.LunarGuard;
import org.polyfrost.polydium.early.OperationInliner;
//? if >= 1.21.11 && < 26.3
/*import org.polyfrost.polydium.vulkan.IrisVulkanGate;*/
import org.slf4j.LoggerFactory;
//? if sodium && >= 26.3 {
import net.caffeinemc.mods.sodium.client.data.config.MixinConfig;
import net.caffeinemc.mods.sodium.mixin.MixinOption;

import java.io.File;
//?}

//? if = 26.2 {
/*import java.nio.file.Files;
import java.util.Locale;
*///?}

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class PolydiumMixinPlugin extends PolyfrostMixinPlugin {
    //? if >= 26.1 {
    private static final String GL_TEXTURE = "com/mojang/blaze3d/opengl/GlTexture", GL_ID = "glId", RENDER_TARGET = "Lcom/mojang/blaze3d/pipeline/RenderTarget;";
    //?} else
    /*private static final String GL_TEXTURE = "net/minecraft/class_10868", GL_ID = "method_68427", RENDER_TARGET = "Lnet/minecraft/class_276;";*/
    private static final String SODIUM_PERF_PACKAGE = "org.polyfrost.polydium.mixin.client.perf.sodium.";
    //? if >= 26.3 {
    private static final String[] SODIUM_PERF_VERSIONS = {"0.9.2", "0.9.3", "0.9.4"};
    //?} else if >= 26.2 {
    /*private static final String[] SODIUM_PERF_VERSIONS = {"0.9.2", "0.9.4"};
    *///?} else if >= 26.1 {
    /*private static final String[] SODIUM_PERF_VERSIONS = {"0.9.2", "0.9.4", "0.8.9", "0.8.10", "0.8.11", "0.8.12"};
    *///?} else if >= 1.21.11 {
    /*private static final String[] SODIUM_PERF_VERSIONS = {"0.8.14", "0.8.15"};
    *///?} else {
    /*private static final String[] SODIUM_PERF_VERSIONS = {"0.8.13", "0.8.14", "0.8.15"};
    *///?}

    //? if >= 26.3 {
    private static final @Nullable String POLYTONE_FLUID_FIXED = null;
    //?} else if >= 26.2 {
    /*private static final String POLYTONE_FLUID_FIXED = "26.2-6.8.4";
    *///?} else if >= 26.1 {
    /*private static final String POLYTONE_FLUID_FIXED = "26.1.2-6.7.3";
    *///?} else if >= 1.21.11 {
    /*private static final @Nullable String POLYTONE_FLUID_FIXED = null;
    *///?} else {
    /*private static final String POLYTONE_FLUID_FIXED = "1.21-4.5.2";
    *///?}

    private static final String SODIUM_VERSION = FabricLoader.getInstance().getModContainer("sodium")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
            .orElse("");

    public static final boolean SODIUM_PERF = Arrays.stream(SODIUM_PERF_VERSIONS).anyMatch(SODIUM_VERSION::startsWith);

    static {
        if (!SODIUM_VERSION.isEmpty() && !SODIUM_PERF)
            LoggerFactory.getLogger("polydium/perf").warn("Polydium's Sodium optimizations are off: Sodium {} is not a supported version", SODIUM_VERSION);
    }

    private static volatile @Nullable ClassNode skyboxifyRenderer;
    private static boolean skyboxifyFarSky;
    private static final String[] FAR_SKY_MIXINS = {".cirrus.MixinCirrusVertexBuffer", ".cirrus.MixinCirrusSkyRenderer", ".nuit.MixinNuitRenderBackend", ".nuit.MixinNuitSkyDisc", ".dh.MixinDhBlazeMetaRenderer", ".dh.MixinDhGlMetaRenderer", ".dh.MixinDhGlShader", ".atmospherics.MixinAtmosphericsSkyPipeline", ".atmospherics.MixinAtmosphericsSkyDome", ".atmospherics.MixinAtmosphericsAfterSky", ".atmospherics.MixinAtmosphericsComets", ".atmospherics.MixinAtmosphericsCelestial", ".atmospherics.MixinAtmosphericsSkyLayers", ".atmospherics.MixinAtmosphericsStars"};
    private static final List<ClassNode> FAR_SKY_TARGETS = new CopyOnWriteArrayList<>();
    private static final Map<String, Boolean> FAR_SKY_HOOKED = new ConcurrentHashMap<>();

    private static final String SODIUM_08_PACKAGE = SODIUM_PERF_PACKAGE + "v08.";
    private static final Set<String> SODIUM_09_ONLY = Set.of(
            SODIUM_PERF_PACKAGE + "MixinAnimatedSpriteMarksRegion",
            SODIUM_PERF_PACKAGE + "MixinSpriteSetRegion",
            SODIUM_PERF_PACKAGE + "MixinSodiumBoxPredicate",
            SODIUM_PERF_PACKAGE + "MixinCullTaskTreePool",
            SODIUM_PERF_PACKAGE + "MixinCullTreeArray",
            SODIUM_PERF_PACKAGE + "MixinCullTreeRelease",
            SODIUM_PERF_PACKAGE + "MixinVisGraphScratch"
    );
    //? if >= 26.1 && < 26.2 {
    /*private static final boolean SODIUM_08 = SODIUM_VERSION.startsWith("0.8.");
    *///?} else {
    private static final boolean SODIUM_08 = false;
    //?}
    public static final boolean SODIUM_V08 = SODIUM_VERSION.startsWith("0.8.");
    private static final String SODIUM_WRITER = "net/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter";
    private static final String SODIUM_VULKAN_PACKAGE = SODIUM_PERF_PACKAGE + "vulkan.";
    private static final String[] SODIUM_VULKAN_09_ONLY = {"MixinVulkanGlTexelBuffer", "MixinVulkanGpuBufferHandle", "MixinVulkanChunkRenderer"};

    private static final String[] DISABLED = System.getProperty("polydium.disable", "").split(",");

    private static final String[] ENABLED = System.getProperty("polydium.enable", "").split(",");

    private static final Map<String, String[]> STAND_DOWN = Map.ofEntries(
            Map.entry("TextWidthCache", new String[]{"modernui"}),
            Map.entry("LtrTextFastPath", new String[]{"modernui"}),
            Map.entry("PreparedText", new String[]{"caxton"}),
            Map.entry("PreparedLanguage", new String[]{"languagereload"}),
            Map.entry("ParticleRotationReuse", new String[]{"vulkanmod"}),
            Map.entry("FenceBatch", new String[]{"vulkanmod"}),
            Map.entry("ImmediateDrawRing", new String[]{"vulkanmod"}),
            Map.entry("OutlineScissor", new String[]{"vulkanmod"}),
            Map.entry("SinglePassTextShadow", new String[]{"caxton"}),
            Map.entry("VulkanBackendList", new String[]{"vulkanmod", "modernui", "longview", "photonics", "physicsmod"}),
            Map.entry("GraphicsApiOption", new String[]{"vulkanmod", "modernui", "longview", "photonics", "physicsmod"}),
            Map.entry("HideReloadOverlay", new String[]{"forcecloseworldloadingscreen", "rrls"}),
            Map.entry("FpsLimit", new String[]{"sodiumfpscapfix", "not-enough-fps"}),
            Map.entry("WaitMeter", new String[]{"vulkanmod"}),
            Map.entry("GlIndirectLegacy", new String[]{"voxy"}),
            Map.entry("TransformSharedDefaults", new String[]{"zakoopt"}),
            // WikiRenderer hides the shadows on blocks outside its picture by hooking the block lookup that the cache skips
            Map.entry("EntityShadowBlockCache", new String[]{"wikirenderer"}),
            // Iris begins its own render passes from the descriptor it passed in, so a clear folded into the load op never runs and its shadow map keeps stale depth
            //? if = 26.3 {
            /*Map.entry("VulkanDeferral", new String[]{"iris"}),
            *///?}
            // Vitrail wraps VulkanRenderPass.pushDescriptors to swap in its comparison samplers and storage bindings, which writing the descriptors directly would skip
            Map.entry("VulkanDescriptorWrite", new String[]{"vitrail"})
    );

    private static final boolean GPU_PROFILER = Boolean.getBoolean("polydium.gpuProfiler");

    private static final String[] OPT_IN = {"UnfocusedFullscreenThrottle"};

    @SuppressWarnings("UnusedVariable") // only read on some Minecraft versions
    private static boolean sodiumVulkanWarned;

    //? if >= 1.21.11 && < 26.2 {
    /*public static final boolean SODIUM_BLOCKS_VULKAN = !SODIUM_VERSION.isEmpty() && !SODIUM_V08 && !SODIUM_PERF;
    *///?}

    private static boolean vulkanBackend() {
        if (isDisabled("VulkanBackendList"))
            return false;
        //? if >= 1.21.11 && < 26.2 {
        /*// Before vulkanAtStartup, which would count an unclean OpenGL start here as a failed Vulkan start
        if (SODIUM_BLOCKS_VULKAN) {
            if (!sodiumVulkanWarned) {
                sodiumVulkanWarned = true;
                if (contains(ENABLED, "VulkanBackendList") || "vulkan".equals(EarlyVulkan.graphicsApi()))
                    LoggerFactory.getLogger("polydium/vulkan").warn("Sodium {} has no Vulkan support in Polydium, staying on OpenGL. Update Sodium to use Vulkan", SODIUM_VERSION);
            }
            return false;
        }
        *///?}
        return contains(ENABLED, "VulkanBackendList") || EarlyVulkan.vulkanAtStartup();
    }

    public static boolean skyboxifyFarSky() {
        ClassNode target = skyboxifyRenderer;
        if (target != null) {
            skyboxifyRenderer = null;
            Set<String> handlers = new HashSet<>(), called = new HashSet<>();
            for (MethodNode method : target.methods) {
                if (method.name.contains("polydium$"))
                    handlers.add(method.name);
                for (AbstractInsnNode insn : method.instructions)
                    if (insn instanceof MethodInsnNode call && call.owner.equals(target.name))
                        called.add(call.name);
            }
            skyboxifyFarSky = !handlers.isEmpty() && called.containsAll(handlers);
        }
        return skyboxifyFarSky;
    }

    public static boolean farSkyHooked(String... handlers) {
        for (String handler : handlers) {
            if (!farSkyHooked(handler))
                return false;
        }
        return true;
    }

    public static boolean farSkyHooked(String handler) {
        Boolean hooked = FAR_SKY_HOOKED.get(handler);
        if (hooked == null) {
            hooked = farSkyHandlerCalled(handler);
            if (hooked == null)
                return false;
            FAR_SKY_HOOKED.put(handler, hooked);
        }
        return hooked;
    }

    private static @Nullable Boolean farSkyHandlerCalled(String handler) {
        for (ClassNode target : FAR_SKY_TARGETS) {
            Set<String> handlers = new HashSet<>(), called = new HashSet<>();
            for (MethodNode method : target.methods) {
                if (method.name.contains(handler))
                    handlers.add(method.name);
                for (AbstractInsnNode insn : method.instructions)
                    if (insn instanceof MethodInsnNode call && call.owner.equals(target.name))
                        called.add(call.name);
            }
            if (!handlers.isEmpty())
                return called.containsAll(handlers);
        }
        return null;
    }

    private static boolean contains(String[] fragments, String name) {
        for (String fragment : fragments) {
            if (!fragment.isEmpty() && (name.contains(fragment) || fragment.contains(name)))
                return true;
        }

        return false;
    }

    public static boolean standsDown(String mixinClassName) {
        if ((mixinClassName.contains("VulkanBackendList") || mixinClassName.contains("GraphicsApiOption")) && FabricLoader.getInstance().getModContainer("distanthorizons")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString().startsWith("2.")).orElse(false))
            return true;

        if (mixinClassName.contains("PresentThread") && Mods.loaded("slipstream") && System.getProperty("os.name", "").startsWith("Mac"))
            return true;

        if (mixinClassName.contains("RenderAheadWaitMeter") && !(Mods.loaded("slipstream") && System.getProperty("os.name", "").startsWith("Mac")))
            return true;

        for (Map.Entry<String, String[]> entry : STAND_DOWN.entrySet()) {
            if (!mixinClassName.contains(entry.getKey()))
                continue;

            for (String mod : entry.getValue()) {
                if (Mods.loaded(mod)) {
                    if (mod.equals("modernui")
                            && (entry.getKey().equals("VulkanBackendList") || entry.getKey().equals("GraphicsApiOption"))
                            && Mods.modernUiSupportsPolydiumVulkan())
                        continue;
                    LoggerFactory.getLogger("polydium/perf").debug("{} stands down: {} is loaded", mixinClassName, mod);
                    return true;
                }
            }
        }

        return false;
    }

    private static final String[] GL_BUFFER_UNIT = {
            "org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferMapFlags",
            "org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferNoUnmapFlush",
            "org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferStorageCoherent"
    };

    private static final Map<String, String[]> REQUIRES = Map.ofEntries(
            Map.entry("OcclusionBoundsBuffers", new String[]{"OcclusionBoundsVertex"}),
            Map.entry("OcclusionBoundsSection", new String[]{"OcclusionRegion", "OcclusionBoundsInfo", "OcclusionBoundsBuffers", "OcclusionBoundsVertex"}),
            Map.entry("OcclusionBoundsSprite", new String[]{"OcclusionBoundsVertex", "OcclusionBoundsBuffers"}),
            Map.entry("OcclusionBoundsConsumer", new String[]{"OcclusionBoundsVertex", "OcclusionBoundsBuffers"}),
            Map.entry("OcclusionCull", new String[]{"OcclusionRegion", "OcclusionListAccessor"}),
            Map.entry("ImmediateDrawRing", new String[]{"ImmediateDrawRingSeparate", "ImmediateDrawRingEmulated", "ImmediateDrawRingFrame", "ImmediateDrawRingClose"}),
            // Ending a step early is only safe if the generator then throws, or DH keeps the unfinished chunks
            Map.entry("DhGenerationSteps", new String[]{"DhChunkGenerator"}),
            Map.entry("BlockEntityRenderDistance", new String[]{"BlockEntityRenderDistanceCenter"}),
            Map.entry("EntityCullingBlockEntityBox", new String[]{"MixinBlockEntityCullBox"}),
            Map.entry("EntityCullingPrefetch", new String[]{"EntityCullingBlockEntityBox", "MixinBlockEntityCullBox", "EntityCullingPrefetchChunk"}),
            Map.entry("ParticleLightBatch", new String[]{"ParticleLightDrain", "ParticleLightSourceInvoker"}),
            Map.entry("ParticleCoreAsyncThreshold", new String[]{"ParticleSoundClientThread"}),
            Map.entry("SpriteMipUpscale", new String[]{"SpriteContentsUpscale"}),
            Map.entry("ItemModelUpscale", new String[]{"SpriteContentsUpscale"}),
            Map.entry("BobbySkyFog", new String[]{"BobbySkyFogUpdate"}),
            // Without the delete hook a deleted framebuffer's id could be cleared in after reuse.
            Map.entry("MixinGlPassDepthClear", new String[]{"MixinGlPassDepthClearDelete"}),
            // The present framebuffer is made through the invoker.
            Map.entry("MixinGlPresentCachedFbo", new String[]{"DirectStateAccessFboInvoker"}),
            //? if < 1.21.10 {
            /*Map.entry("OpaqueSpriteParticle", new String[]{"SpriteContentsTransparency", "OpaqueParticleRenderOrder"}),
            *///?} else {
            Map.entry("OpaqueSpriteParticle", new String[]{"SpriteContentsTransparency"}),
            //?}
            Map.entry("OpaqueItemCutout", new String[]{"SpriteContentsTransparency"}),
            Map.entry("GlIndirectTerrainBatch", new String[]{"GlRenderPassIrisTessellation"}),
            Map.entry("GlIndirectTerrainPrepare", new String[]{"GlIndirectTerrainBatch"}),
            Map.entry("GlIndirectTerrainQueue", new String[]{"GlIndirectTerrainPrepare", "GlIndirectTerrainBatch", "GlRenderPassIrisTessellation"}),
            Map.entry("CullTreeRelease", new String[]{"CullTaskTreePool"}),
            Map.entry("VignetteSkip", new String[]{"VignetteSkipReload"}),
            Map.entry("MinecraftPresentThread", new String[]{"GpuSurfaceDiscard"}),
            Map.entry("VulkanDeferral", new String[]{"VulkanSampledAttachment", "VulkanBlitLayout"}),
            Map.entry("FrozenSpriteAtlas", new String[]{"FrozenSpriteState"}),
            Map.entry("GuiItemBake", new String[]{"GuiItemBakeState", "GuiItemBakeTick", "GuiItemBakeSlot", "GuiItemBakeAtlas", "GuiItemAtlasReuse", "GuiItemBakeSpecialModel"}),
            Map.entry("ParticleAirCollision", new String[]{"ParticleCollisionReach", "ParticleCollisionReachSection", "ParticleCollisionReachChunk", "ParticleCollisionReachViewRadius"})
    );

    private static final String SODIUM_ENTITY_CULL = SODIUM_PERF_PACKAGE + "MixinSodiumEntityCull";
    //? if sodium && >= 26.3 {
    public static final boolean SODIUM_ENTITY_CULL_SWAP = SODIUM_PERF && !isDisabled(SODIUM_ENTITY_CULL) && sodiumMixinEnabled("features.render.entity.cull.EntityRendererMixin");

    // Honours sodium-mixins.properties and other mods' sodium:options, so a cull the user turned off stays off.
    private static boolean sodiumMixinEnabled(String mixin) {
        MixinOption option = MixinConfig.load(new File("./config/sodium-mixins.properties")).getEffectiveOptionForMixin(mixin);
        return option != null && option.isEnabled();
    }
    //?} else
    /*public static final boolean SODIUM_ENTITY_CULL_SWAP = false;*/

    public static boolean isDisabled(String mixinClassName) {
        if (contains(DISABLED, mixinClassName))
            return true;

        if (mixinClassName.contains(".backport.") && mixinClassName.endsWith("Backport")) {
            String vanilla = mixinClassName.replace(".backport.", ".");
            if (contains(DISABLED, vanilla.substring(0, vanilla.length() - "Backport".length())))
                return true;
        }

        for (String member : GL_BUFFER_UNIT) {
            if (!member.equals(mixinClassName))
                continue;

            for (String other : GL_BUFFER_UNIT) {
                if (contains(DISABLED, other))
                    return true;
            }
        }

        for (Map.Entry<String, String[]> entry : REQUIRES.entrySet()) {
            if (!mixinClassName.contains(entry.getKey()))
                continue;

            for (String required : entry.getValue()) {
                if (contains(DISABLED, required))
                    return true;
            }
        }

        return false;
    }

    // What these mixins shadow: a missing @Shadow member would crash the game, whatever require says
    public static final List<String> ETF_IDLE_MOUNT_MEMBERS = List.of("static stateStack Ljava/util/Deque;", "static renderLayerModifyStack Ljava/util/Deque;", "static currentModelPartDepth I");
    public static final List<String> EMPTY_LOOKUP_MEMBERS = List.of("getLastEntryCount ()I");

    private static boolean targetHas(String targetClassName, String mixinClassName, List<String> members) {
        try {
            if (hasMembers(xaeroNode(targetClassName), members))
                return true;
        } catch (Exception ignored) {
            // a class that can't be read counts as changed
        }

        LoggerFactory.getLogger("polydium/perf").debug("{} stands down: {} has changed", mixinClassName, targetClassName);
        return false;
    }

    /**
     * Whether the class itself declares every one of these, each written as "[static ]name descriptor".
     */
    public static boolean hasMembers(ClassNode target, List<String> members) {
        Set<String> declared = new HashSet<>();
        for (FieldNode field : target.fields)
            declared.add(((field.access & Opcodes.ACC_STATIC) != 0 ? "static " : "") + field.name + " " + field.desc);
        for (MethodNode method : target.methods)
            declared.add(((method.access & Opcodes.ACC_STATIC) != 0 ? "static " : "") + method.name + " " + method.desc);
        return declared.containsAll(members);
    }

    private record DhHook(String method, @Nullable String desc, boolean isStatic, List<String> calls) {
    }

    private static final String DH_CHUNK_GENERATOR = "com.seibel.distanthorizons.common.wrappers.worldGeneration.DhChunkGenerator";
    private static final DhHook DH_CHUNK_GENERATOR_HOOK = new DhHook("throwIfThreadInterrupted", "()V", true, List.of("java/lang/Thread.interrupted()Z"));
    private static final Map<String, DhHook> DH_LEAVE_HOOKS = Map.of(
            "MixinDhSharedApi", new DhHook("setDhWorld", null, true, List.of("java/lang/System.gc()V")),
            "MixinDhPriorityTaskPicker", new DhHook("shutdownNow", null, false,
                    List.of("com/seibel/distanthorizons/core/util/threading/PriorityTaskPicker$Executor.awaitTermination(JLjava/util/concurrent/TimeUnit;)Z")),
            "MixinDhRateLimitedThreadPool", new DhHook("afterExecute", null, false, List.of("java/lang/Thread.sleep(J)V")),
            "MixinDhChunkGenerator", DH_CHUNK_GENERATOR_HOOK,
            "MixinDhGenerationSteps", new DhHook("generateGroup", null, false, List.of("java/util/Iterator.hasNext()Z")),
            "MixinDhLodQuadTree", new DhHook("lambda$tryRefreshRenderingBeaconsAsync$", null, false, List.of("java/lang/Thread.sleep(J)V")),
            "MixinDhLodRenderSection", new DhHook("lambda$uploadRenderDataToGpuAsync$", "(Ljava/util/concurrent/CompletableFuture;)V", false,
                    List.of("java/util/concurrent/CompletableFuture.join()Ljava/lang/Object;",
                            "com/seibel/distanthorizons/core/util/objects/pooling/PhantomArrayList/PhantomArrayListCheckout.close()V")));

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    // Leaving the upload wait without also holding back the buffer release would free memory that is still being read
    private static boolean dhMatches(DhHook hook, String targetClassName, String mixinClassName) {
        boolean matches = false;
        try {
            for (MethodNode method : xaeroNode(targetClassName).methods) {
                if (!(hook.method.endsWith("$") ? method.name.startsWith(hook.method) : method.name.equals(hook.method)) || (hook.desc != null && !method.desc.equals(hook.desc)))
                    continue;
                Set<String> calls = new HashSet<>();
                for (AbstractInsnNode insn : method.instructions)
                    if (insn instanceof MethodInsnNode call)
                        calls.add(call.owner + "." + call.name + call.desc);
                if (!calls.containsAll(hook.calls) || (method.access & Opcodes.ACC_STATIC) != 0 != hook.isStatic)
                    return dhStandsDown(targetClassName, mixinClassName);
                matches = true;
            }
        } catch (ClassNotFoundException e) {
            // Which generation steps exist depends on the DH version
            if (targetClassName.contains(".worldGeneration.step."))
                return false;
        } catch (Exception ignored) {
            // a class that can't be read counts as changed
        }
        return matches || dhStandsDown(targetClassName, mixinClassName);
    }

    private static boolean dhStandsDown(String targetClassName, String mixinClassName) {
        LoggerFactory.getLogger("polydium/perf").warn("Installed Distant Horizons doesn't match {} on {}, skipping it there", mixinClassName, targetClassName);
        return false;
    }

    private static boolean xaeroCompatible(String targetClassName, String mixinClassName) {
        boolean worldMap = mixinClassName.endsWith(".MixinMapProcessor");
        if (worldMap ? !Mods.loaded("xaeroworldmap") : !Mods.loaded("xaerominimap") && !Mods.loaded("xaerominimapfair")) return false;
        boolean compatible;
        try {
            ClassNode target = xaeroNode(targetClassName);
            compatible = worldMap ? xaeroWorldMapMatches(target) : mixinClassName.endsWith(".MixinRadarIconManager") ? xaeroRadarMatches(target) : xaeroMatches(target);
        } catch (Exception e) {
            compatible = false;
        }
        if (!compatible) LoggerFactory.getLogger("polydium/perf").warn("Installed Xaero's {} doesn't match {}, skipping it", worldMap ? "World Map" : "Minimap", mixinClassName);
        return compatible;
    }

    private static boolean xaeroRadarMatches(ClassNode target) {
        return xaeroMethod(target, "get") != null && xaeroMethod(target, "reset") != null
                && target.fields.stream().anyMatch(f -> f.name.equals("DOT"))
                && target.methods.stream().filter(m -> m.name.startsWith("get"))
                        .allMatch(m -> (m.desc.startsWith("(Lnet/minecraft/world/entity/Entity;") || m.desc.startsWith("(Lnet/minecraft/class_1297;")) && m.desc.endsWith(")Lxaero/common/icon/XaeroIcon;"));
    }

    private static boolean xaeroWorldMapMatches(ClassNode target) {
        MethodNode process = xaeroMethod(target, "onRenderProcess");
        return process != null
                && xaeroInvokes(process, "xaero/map/region/LeveledRegion", "shouldBeProcessed", "()Z")
                && xaeroInvokes(process, "xaero/map/region/texture/RegionTexture", "isUploaded", "()Z")
                && xaeroInvokes(process, "xaero/map/graphics/TextureUploader", "uploadTextures", "()V");
    }

    private static boolean xaeroMatches(ClassNode target) throws Exception {
        //? if < 1.21.6 {
        /*MethodNode render = xaeroMethod(target, "renderChunksToFBO");
        ClassNode processor = xaeroNode("xaero.common.minimap.MinimapProcessor");
        return render != null && target.fields.stream().anyMatch(f -> f.name.equals("rotationFramebuffer"))
            && render.desc.contains("Lxaero/common/minimap/MinimapProcessor;")
            && xaeroMethod(processor, "getMinimapZoom") != null && xaeroMethod(processor, "getTargetZoom") != null
            && xaeroArgs(render, Type.INT_TYPE) >= 3 && xaeroArgs(render, Type.BOOLEAN_TYPE) >= 3
            && xaeroMethod(xaeroNode("xaero.hud.compat.mods.ImmediatelyFastHelper"), "triggerBatchingBuffersFlush") != null;
        *///?} else {
        ClassNode state = xaeroNode("xaero.hud.minimap.render.MinimapPipRenderState");
        for (String getter : List.of("getWidth", "getHeight", "getScale", "getMinimapScale", "getSize", "getBoxSize")) {
            if (xaeroMethod(state, getter) == null) return false;
        }
        ClassNode processor = xaeroNode("xaero.common.minimap.MinimapProcessor");
        for (String method : List.of("updateZoom", "getMinimapZoom", "getTargetZoom")) {
            if (xaeroMethod(processor, method) == null) return false;
        }
        if (xaeroMethod(target, "textureIsReadyToBlit") != null) return false;
        //? if >= 26.3 {
        MethodNode prepare = xaeroMethod(target, "prepare");
        if (prepare == null || !xaeroInvokes(prepare, "xaero_mm_prepareTexturesAndProjection") || !xaeroInvokes(prepare, "renderToTexture")) return false;
        //?}
        return true;
        //?}
    }

    private static boolean optiGuiIniFilterMatches(String targetClassName) {
        boolean compatible;
        try {
            ClassNode target = xaeroNode(targetClassName);
            compatible = target.methods.stream().anyMatch(m -> m.name.equals("getReplaceableTextures") && m.desc.equals("()Ljava/util/Set;"))
                    && target.methods.stream().anyMatch(m -> m.name.equals("getRawSelectorData") && m.desc.equals("()Ljava/lang/Iterable;"));
        } catch (Exception e) {
            compatible = false;
        }
        if (!compatible) LoggerFactory.getLogger("polydium/compat").warn("Installed OptiGUI doesn't match {}, skipping it", targetClassName);
        return compatible;
    }

    private static boolean sspbHasVanillaCalcInit() {
        if (!Mods.loaded("sspb")) return false;
        try {
            ClassNode mixin = xaeroNode("rynnavinx.sspb.common.mixin.sodium.SmoothLightPipelineMixin");
            return mixin.methods.stream().anyMatch(m -> m.name.equals("sspb$initVanillaCalc") && m.desc.equals("()V"));
        } catch (Exception e) {
            return false;
        }
    }

    private static ClassNode xaeroNode(String name) throws Exception {
        return MixinService.getService().getBytecodeProvider().getClassNode(name);
    }

    private static @Nullable MethodNode xaeroMethod(ClassNode node, String name) {
        return node.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElse(null);
    }

    @SuppressWarnings("UnusedMethod") // only called on some Minecraft versions
    private static int xaeroArgs(MethodNode method, Type type) {
        int n = 0;
        for (Type arg : Type.getArgumentTypes(method.desc)) if (arg.equals(type)) n++;
        return n;
    }

    private static boolean xaeroInvokes(MethodNode method, String owner, String name, String desc) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name) && call.desc.equals(desc)) return true;
        }
        return false;
    }

    @SuppressWarnings("UnusedMethod") // only called on some Minecraft versions
    private static boolean xaeroInvokes(MethodNode method, String name) {
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && call.name.equals(name)) return true;
        }
        return false;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return allows(targetClassName, mixinClassName) && super.shouldApplyMixin(targetClassName, mixinClassName);
    }

    // @Pseudo mixins into mods that aren't installed need no check here, PolyfrostMixinPlugin leaves them out
    private static boolean allows(String targetClassName, String mixinClassName) {
        if (!GPU_PROFILER && (mixinClassName.contains(".gpuprofile.") || mixinClassName.contains("MixinGpuProfile")))
            return false;

        if (isDisabled(mixinClassName))
            return false;

        if (mixinClassName.endsWith(".MixinParticleExtractDefer") && isDisabled(mixinClassName + "Submit"))
            return false;

        if (standsDown(mixinClassName))
            return false;

        if (mixinClassName.contains(".perf.xaero."))
            return xaeroCompatible(targetClassName, mixinClassName);

        if (contains(OPT_IN, mixinClassName) && !contains(ENABLED, mixinClassName))
            return false;

        if ((mixinClassName.contains("MixinOcclusion") || mixinClassName.contains("WaitMeter")) && isDisabled("OcclusionCull"))
            return false;

        if (mixinClassName.contains("ParticleCollisionReach") && isDisabled("ParticleAirCollision"))
            return false;

        if (mixinClassName.contains("VulkanBackendList") && !vulkanBackend())
            return false;

        // ETF 7.2.7 pools ETFSubmitData itself
        if (mixinClassName.endsWith(".MixinEtfSubmitDataPool") && !Mods.loadedBefore("entity_texture_features", "7.2.7"))
            return false;

        DhHook dhHook = DH_LEAVE_HOOKS.get(simpleName(mixinClassName));
        if (dhHook != null)
            return Mods.loaded("distanthorizons") && dhMatches(dhHook, targetClassName, mixinClassName)
                    && (!mixinClassName.endsWith(".MixinDhGenerationSteps") || dhMatches(DH_CHUNK_GENERATOR_HOOK, DH_CHUNK_GENERATOR, mixinClassName));

        if (mixinClassName.contains(".perf.etf.") && (!Mods.loaded("entity_texture_features") || Mods.loadedBefore("entity_texture_features", "7.2.0")))
            return false;

        if (mixinClassName.contains(".perf.emf.") && (!Mods.loaded("entity_model_features") || Mods.loadedBefore("entity_model_features", "3.3.0")))
            return false;

        if (mixinClassName.endsWith(".MixinGammaOptionGate") && !Mods.loaded("gammautils"))
            return false;

        if (mixinClassName.endsWith(".MixinPolytoneFluidExtraModifiers")
                && POLYTONE_FLUID_FIXED != null && !Mods.loadedBefore("polytone", POLYTONE_FLUID_FIXED))
            return false;

        if (mixinClassName.contains(".compat.betternightvision.") && !Mods.loadedBefore("betternightvision", "1.0.7"))
            return false;

        if (mixinClassName.contains(".compat.mountopacity.") && (!Mods.loaded("mountopacity") || Mods.loadedBefore("mountopacity", "1.1.0") || !Mods.loadedBefore("mountopacity", "1.2.6")))
            return false;

        if (mixinClassName.endsWith(".MixinEtfIdleMount") && !targetHas(targetClassName, mixinClassName, ETF_IDLE_MOUNT_MEMBERS))
            return false;

        if (mixinClassName.endsWith(".MixinDynamicLightEmptyLookup") && (!Mods.loaded("lambdynlights") || !targetHas(targetClassName, mixinClassName, EMPTY_LOOKUP_MEMBERS)))
            return false;

        if (mixinClassName.contains(".MixinBlockEntityLightCache") && Mods.DYNAMIC_LIGHTS)
            return false;

        if (mixinClassName.contains(".perf.sodiumextra.") && !Mods.loaded("sodium-extra"))
            return false;

        if (mixinClassName.contains(".perf.tiertagger.") && !Mods.loaded("tiertagger") && !Mods.loaded("tier-tagger"))
            return false;

        if (mixinClassName.contains(".perf.shieldstatus.") && !Mods.loaded("shieldstatus"))
            return false;

        if (mixinClassName.contains(".perf.modmenu.") && !Mods.loaded("modmenu"))
            return false;

        if (mixinClassName.contains(".perf.atmospherics.") && !Mods.loaded("atmospherics"))
            return false;

        if (mixinClassName.endsWith(".MixinSkyLightSourcesUpdate") && !Mods.loadedBefore("scalablelux", "0.3.0-alpha"))
            return false;

        if ((mixinClassName.endsWith(".MixinClientLightBudget") || mixinClassName.endsWith(".MixinClientLightBudgetTick") || mixinClassName.endsWith(".MixinClientLightBudgetFlush") || mixinClassName.endsWith(".MixinSkyLightSourcesFallback") || mixinClassName.endsWith(".MixinChunkLoadDirtyOnce")) && !Mods.loaded("scalablelux"))
            return false;

        if ((mixinClassName.endsWith(".MixinLightNibbleView") || mixinClassName.endsWith(".MixinClonedLightView")) && !Mods.loaded("scalablelux"))
            return false;

        if ((mixinClassName.endsWith(".MixinParticleCoreFinalizeCycle") || mixinClassName.endsWith(".MixinParticleCoreFinalizeDead") || mixinClassName.endsWith(".MixinParticleCoreLightCacheRead") || mixinClassName.endsWith(".MixinParticleTickOverlap") || mixinClassName.endsWith(".MixinParticleTickOverlapFrame") || mixinClassName.contains(".MixinParticleExtractDefer") || mixinClassName.endsWith(".MixinParticleCoreAsyncThreshold") || mixinClassName.endsWith(".MixinParticleGroupVanillaOnly")) && !Mods.loaded("particle_core"))
            return false;

        if ((mixinClassName.endsWith(".MixinParticleTickOverlap") || mixinClassName.endsWith(".MixinParticleTickOverlapFrame") || mixinClassName.contains(".MixinParticleExtractDefer")) && Mods.loaded("smart_particles"))
            return false;

        if (mixinClassName.endsWith(".MixinParticleCoreAsyncThreshold") && Mods.loaded("lambdynlights") && isDisabled("org.polyfrost.polydium.mixin.client.perf.lambdynlights.MixinParticleLightBatch"))
            return false;

        if (mixinClassName.endsWith(".MixinParticleCoreAsyncThreshold") && (Mods.loaded("eg_particle_interactions") || Mods.loaded("particular") || Mods.loaded("ripple") || Mods.loaded("smart_particles")))
            return false;

        if ((mixinClassName.endsWith(".MixinParticleLightBatch") || mixinClassName.endsWith(".MixinParticleLightDrain") || mixinClassName.endsWith(".ParticleLightSourceInvoker"))
                && !(Mods.loaded("lambdynlights") && Mods.loaded("particle_core")))
            return false;

        if (mixinClassName.contains(".compat.cwb.") && !Mods.loaded("cwb"))
            return false;

        if (mixinClassName.contains(".compat.krypton.") && !kryptonE4mcConflict())
            return false;

        if (mixinClassName.contains(".compat.optigui.") && (!Mods.loaded("optigui") || !optiGuiIniFilterMatches(targetClassName)))
            return false;

        if (mixinClassName.contains(".compat.languagereload.") && !Mods.loaded("languagereload"))
            return false;

        if (mixinClassName.contains(".compat.tooltipscroll.") && !Mods.loaded("tooltipscroll"))
            return false;

        if (mixinClassName.contains(".compat.sspb.") && !sspbHasVanillaCalcInit())
            return false;

        if (mixinClassName.endsWith(".MixinFlashbackEmptyScissor") && !Mods.loadedBefore("flashback", "0.43.7"))
            return false;

        if (mixinClassName.contains(".compat.remembermytxt.") && !Mods.loaded("remember-my-txt"))
            return false;

        if (mixinClassName.contains(".MixinBobbySkyFog") && !Mods.loaded("bobby"))
            return false;

        if (mixinClassName.contains(".compat.bobby.") && !Mods.loaded("bobby"))
            return false;

        if ((mixinClassName.endsWith(".MixinEntityCullingBlockEntityBox") || mixinClassName.endsWith(".MixinBlockEntityCullBox") || mixinClassName.contains(".MixinEntityCullingPrefetch")) && !Mods.loaded("entityculling"))
            return false;

        if (mixinClassName.endsWith(".MixinBlockModelHookPrecheck") && !Mods.loaded("obe") && !Mods.loaded("overflowanimations"))
            return false;

        if ((mixinClassName.endsWith(".MixinTransitionRefShare") || mixinClassName.endsWith(".MixinTransitionRefHolder")) && !Mods.loaded("transition"))
            return false;

        // Vulkan fences are a submit index and cost nothing to create. One taken after present would also wait on
        // the next frame's submit.
        if (mixinClassName.contains("FenceBatch") && vulkanBackend())
            return false;

        if (mixinClassName.endsWith("MixinVulkanOwoBlur") && !Mods.loaded("owo"))
            return false;

        if ((mixinClassName.endsWith("MixinIrisUppercasePaths") || mixinClassName.endsWith("MixinIrisForeignProgramBind") || mixinClassName.contains(".MixinIrisVkOnly")) && !Mods.loaded("iris"))
            return false;

        //? if >= 26.3 && < 26.4 {
        /*if (mixinClassName.contains(".MixinIrisVkProtection") && (!Mods.loaded("iris")
                || PolydiumMixinPlugin.class.getClassLoader().getResource("net/irisshaders/iris/vulkan/IrisVKProtection.class") != null))
            return false;
        *///?}

        if (mixinClassName.endsWith("MixinBlocksParallelCache") && Mods.loaded("modernfix")
                && PolydiumMixinPlugin.class.getClassLoader().getResource("org/embeddedt/modernfix/common/mixin/perf/reduce_blockstate_cache_rebuilds/BlocksMixin.class") != null)
            return false;

        // fixedminecraft registers its blocks from inside a block state cache build; deferring that build past the
        // point where Fabric API starts initializing caches of newly registered blocks makes it re-enter itself
        if (mixinClassName.endsWith("MixinBlocksParallelCache") && Mods.loaded("fixedminecraft"))
            return false;

        if (mixinClassName.endsWith("MixinFontrastConfig") && !Mods.loaded("fontrast"))
            return false;

        if (mixinClassName.endsWith("MixinVulkanBackendListImGui") && !Mods.loaded("flashback") && !Mods.loaded("axiom"))
            return false;

        if (mixinClassName.startsWith(SODIUM_VULKAN_PACKAGE))
            return SODIUM_V08 ? !Arrays.asList(SODIUM_VULKAN_09_ONLY).contains(mixinClassName.substring(SODIUM_VULKAN_PACKAGE.length()))
                    : SODIUM_PERF && !mixinClassName.contains("Sodium08");

        if (mixinClassName.endsWith(".MixinSodiumVisibleChunkCount"))
            return Mods.loaded("sodium");

        if (mixinClassName.equals(SODIUM_ENTITY_CULL))
            return SODIUM_ENTITY_CULL_SWAP;

        if (!mixinClassName.startsWith(SODIUM_PERF_PACKAGE))
            return true;

        if (!SODIUM_PERF)
            return false;

        if (mixinClassName.startsWith(SODIUM_08_PACKAGE))
            return SODIUM_08;

        return !SODIUM_08 || !SODIUM_09_ONLY.contains(mixinClassName);
    }

    private static boolean kryptonE4mcConflict() {
        return Mods.loaded("e4mc") && Mods.loadedBefore("krypton", "0.3.3");
    }

    @Override
    public void onLoad(String mixinPackage) {
        super.onLoad(mixinPackage);
        LunarGuard.check();
        // e4mc and Krypton before 0.3.3 both redirect Crypt.getCipher in handleKey, so the second fails to apply and
        // every login crashes. Krypton's redirect covers e4mc's case once it skips null keys (MixinKryptonNullSessionKey).
        //? if < 26.4 {
        /*if (kryptonE4mcConflict())
            MixinAnnotationAdjusterRegistrar.register((targets, mixin, handler, annotation) ->
                mixin.replace('/', '.').equals("link.e4mc.mixin.ServerLoginPacketListenerImplMixin") && handler.name.equals("getCipher") ? null : annotation);
        *///?}
        MixinInternals.registerExtension(new StartupProtection());
        //? if >= 1.21.11 {
        new EarlyVulkanPreLaunch().beforeMixinSelection();
        //?}
        //? if = 26.2 {
        /*if (Mods.loaded("iris"))
            syncIrisBackend();
        *///?}
        if (!isDisabled("OperationInliner"))
            MixinInternals.registerExtension(new OperationInliner("particle_core", "mountopacity", "overflowparticles", "obe", "inline"));
        if (!isDisabled("LocalRefHoister") && Mods.loaded("sodium"))
            MixinInternals.registerExtension(new LocalRefHoister());
        //? if >= 1.21.11 && < 26.2 {
        /*if (vulkanBackend() && !standsDown("VulkanBackendList") && Mods.loaded("iris"))
            IrisVulkanGate.apply();
        *///?}
    }

    //? if = 26.2 {
    /*private static void syncIrisBackend() {
        try {
            boolean vulkan = Files.readAllLines(FabricLoader.getInstance().getGameDir().resolve("options.txt")).stream()
                .anyMatch(line -> line.startsWith("preferredGraphicsBackend:") && line.toLowerCase(Locale.ROOT).contains("vulkan"));
            MixinService.getService().getClassProvider().findClass("net.irisshaders.iris.mixin.IrisMixinPlugin", true)
                .getField("usingVulkan").setBoolean(null, vulkan);
            // the nested polydium-iris-vulkan mod takes over, so stock Iris's Vulkan placeholders must not apply
            if (vulkan && IrisVulkanGate.PORT)
                IrisVulkanGate.apply();
        } catch (ClassNotFoundException ignored) {
            // the optional class isn't there, so its integration stays off
        } catch (Throwable t) {
            LoggerFactory.getLogger("polydium/perf").warn("Couldn't sync Iris graphics backend", t);
        }
    }
    *///?}

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        super.acceptTargets(myTargets, otherTargets);
        for (String target : otherTargets)
            StartupProtection.checkTarget(target);
    }

    static final class StartupProtection implements IExtension {
        static void checkTarget(String name) {
            if (!name.startsWith("org"))
                return;
            switch (name.replace('/', '.')) {
                case "org.polyfrost.polydium.early.LunarGuard",
                        "org.polyfrost.polydium.early.LunarMixinCheck",
                        "org.polyfrost.polydium.early.EarlyVulkan",
                        "org.polyfrost.polydium.early.EarlyVulkanPreLaunch",
                        "org.polyfrost.polydium.client.PolydiumClient",
                        "org.polyfrost.polydium.mixin.PolydiumMixinPlugin",
                        "org.polyfrost.polydium.mixin.PolydiumMixinPlugin$StartupProtection" ->
                    throw new IllegalStateException("Polydium does not allow mixins targeting its startup checks (" + name + "). Remove the conflicting mod or client.");
            }
        }

        @Override
        public boolean checkActive(MixinEnvironment environment) {
            return true;
        }

        @Override
        public void preApply(ITargetClassContext context) {
            checkTarget(context.getClassNode().name);
        }

        @Override
        public void postApply(ITargetClassContext context) {
        }

        @Override
        public void export(MixinEnvironment environment, String name, boolean force, ClassNode node) {
        }
    }

    private static final String[] SODIUM_GL_HANDLERS = {"sodium$preRender", "sodium$postRender", "sodium$preSwapBuffers", "sodium$postContextReady"};

    @SuppressWarnings("RedundantControlFlow") // the continue keeps the pattern-matched guards readable
    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        super.postApply(targetClassName, targetClass, mixinClassName, mixinInfo);
        if (mixinClassName.startsWith(SODIUM_PERF_PACKAGE))
            prefixSodiumWriterCalls(targetClass, sodiumWriterMethods());

        if (mixinClassName.endsWith(".skyboxify.MixinSkyFeatureRenderer")) {
            // MixinExtras only wires up @WrapOperation call sites after every postApply, so inspect the class once it's fully transformed
            skyboxifyRenderer = targetClass;
            return;
        }

        for (String farSky : FAR_SKY_MIXINS) {
            if (mixinClassName.endsWith(farSky)) {
                FAR_SKY_TARGETS.add(targetClass);
                return;
            }
        }

        if (mixinClassName.endsWith(".MixinModelPartCallbackPool")) {
            for (MethodNode method : targetClass.methods)
                poolCancellableCallbacks(method);
            return;
        }

        if (mixinClassName.endsWith(".MixinEtfSubmitDataPool")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.equals("<init>"))
                    poolEtfSubmitData(method);
            return;
        }

        if (mixinClassName.endsWith(".MixinGammaOptionGate")) {
            for (MethodNode method : targetClass.methods)
                precheckCallbacks(targetClass, method, "gammautils$getModValue");
            return;
        }

        if (mixinClassName.endsWith(".MixinBlockModelHookPrecheck")) {
            for (MethodNode method : targetClass.methods)
                precheckCallbacks(targetClass, method, "obe$getBlockStateModel", "overflowanimations$fastGrass");
            return;
        }

        if (mixinClassName.endsWith(".MixinLightSourceSetRemove")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.equals("removeLightSource") && method.desc.equals("(Ldev/lambdaurora/lambdynlights/engine/source/EntityDynamicLightSourceBehavior;)V"))
                    setRemoveLightSource(method);
            return;
        }

        if (mixinClassName.endsWith(".MixinParticleTickOverlap")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.endsWith("asyncParticleTicking") && method.desc.startsWith("(Ljava/util/Map;Ljava/util/function/BiConsumer;"))
                    deferParticleCoreJoin(method);
            return;
        }

        if (mixinClassName.endsWith(".MixinParticleLightDrain") || mixinClassName.endsWith(".MixinParticleCoreFinalizeDead")) {
            // ParticleTickOverlap only exists on 1.21.10+; below that ParticleLightBatch keys off the common pool Particle Core already uses.
            //? if >= 1.21.10 {
            for (MethodNode method : targetClass.methods)
                if (method.name.endsWith("asyncParticleTicking") && method.desc.startsWith("(Ljava/util/Map;Ljava/util/function/BiConsumer;"))
                    trackParticleCoreTasks(method);
            //?}
            return;
        }

        if (mixinClassName.endsWith(".MixinParticleCoreAsyncThreshold")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.endsWith("asyncParticleTicking") && method.desc.startsWith("(Ljava/util/Map;Ljava/util/function/BiConsumer;")) {
                    lowerParticleCoreAsyncThreshold(method);
                    trackParticleCoreTasks(method);
                }
            return;
        }

        if (mixinClassName.endsWith(".MixinChunkLoadDirtyOnce")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.endsWith("$postChunkLoadHook"))
                    chunkLoadDirtyOnce(targetClass, method);
            return;
        }

        if (mixinClassName.endsWith(".MixinExpandedCylindricalGate")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.equals("processQueue"))
                    gateExpandedCylindricalTraversal(targetClass, method);
            return;
        }

        if (mixinClassName.endsWith(".MixinClientLightBudget")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.equals("propagateChanges") && method.desc.equals("()V"))
                    budgetLightTasks(targetClass, method);
            return;
        }

        // every method, since names are obfuscated on 1.21.x; this::splitLines is the only lambda capturing just this
        if (mixinClassName.endsWith(".MixinTextDisplaySplitter")) {
            for (MethodNode method : targetClass.methods)
                cacheThisLambdas(targetClass, method);
            return;
        }

        if (mixinClassName.endsWith(".MixinBlockRendererLambdaCache")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.equals("renderModel"))
                    cacheThisLambdas(targetClass, method);
            return;
        }

        if (mixinClassName.endsWith(".MixinTransitionRefShare")) {
            for (MethodNode method : targetClass.methods)
                if (method.name.equals("setTransitionEntity") && method.desc.endsWith(";)V"))
                    shareTransitionRef(method);
            return;
        }

        if (mixinClassName.endsWith(".MixinFaceCullCacheFix")) {
            for (MethodNode method : targetClass.methods)
                fixBitMaskEqualsOne(method);
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanBackendListAsyncParticles")) {
            ClassNode renamed = new ClassNode();
            targetClass.accept(new ClassRemapper(renamed, new Remapper(Opcodes.ASM9) {
                @Override
                public String map(String name) {
                    return name.startsWith("net/vulkanmod/") || name.endsWith("/compat/vulkanmod/RendererAddon")
                            ? "org/polyfrost/polydium/vulkan/AsyncParticlesVulkan$" + name.substring(name.lastIndexOf('/') + 1) : name;
                }
            }));
            targetClass.fields = renamed.fields;
            targetClass.methods = renamed.methods;
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanBackendListDistantHorizons")) {
            //? if >= 26.1 {
            for (MethodNode method : targetClass.methods) {
                if (!method.name.equals("setClipPlanes") || !method.desc.equals("(FF)V"))
                    continue;

                InsnList zeroToOne = new InsnList();
                LabelNode proceed = new LabelNode();
                zeroToOne.add(new FieldInsnNode(Opcodes.GETSTATIC, "org/polyfrost/polydium/vulkan/VulkanActive", "active", "Z"));
                zeroToOne.add(new JumpInsnNode(Opcodes.IFEQ, proceed));
                for (String field : new String[]{"m22", "m23"}) {
                    zeroToOne.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    zeroToOne.add(new VarInsnNode(Opcodes.FLOAD, 1));
                    zeroToOne.add(new VarInsnNode(Opcodes.FLOAD, 2));
                    zeroToOne.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/polydium/vulkan/DistantHorizonsVulkan", field, "(FF)F"));
                    zeroToOne.add(new FieldInsnNode(Opcodes.PUTFIELD, targetClass.name, field, "F"));
                }
                zeroToOne.add(new InsnNode(Opcodes.RETURN));
                zeroToOne.add(proceed);
                method.instructions.insert(zeroToOne);
            }
            //?}
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanDhLightmap")) {
            for (MethodNode method : targetClass.methods)
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (insn instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST && cast.desc.equals(GL_TEXTURE))
                        method.instructions.remove(cast);
                    else
                        if (insn instanceof MethodInsnNode call && call.name.equals(GL_ID) && call.owner.equals(GL_TEXTURE))
                            method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/polydium/vulkan/VulkanActive", "textureId", "(Ljava/lang/Object;)I"));
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanOwoBlur")) {
            for (MethodNode method : targetClass.methods) {
                if (!method.name.endsWith("drawBlur"))
                    continue;

                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (insn instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST && cast.desc.equals(OWO_GL_ENCODER))
                        method.instructions.remove(cast);
                    else
                        if (insn instanceof MethodInsnNode call && call.owner.equals(OWO_GL_ENCODER) && call.name.equals("owo$setInRenderPass"))
                            method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, OWO_VULKAN, "setInRenderPass", "(Ljava/lang/Object;Z)V"));
                        else
                            if (insn instanceof MethodInsnNode call && call.name.equals("copyTextureToTexture") && call.owner.equals("com/mojang/renderpearl/api/commands/CommandEncoder"))
                                method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, OWO_VULKAN, "copyTextureToTexture", "(L" + call.owner + ";" + call.desc.substring(1)));
            }
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanOwoBraid")) {
            for (MethodNode method : targetClass.methods) {
                for (AbstractInsnNode insn : method.instructions)
                    if (insn instanceof MethodInsnNode call && call.owner.equals("org/lwjgl/glfw/GLFW") && call.name.equals("glfwDestroyWindow"))
                        call.owner = OWO_VULKAN;

                InsnList body = new InsnList();
                if (method.name.equals("withContext") && method.desc.equals("(JLjava/lang/Runnable;)V")) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 2));
                    body.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/lang/Runnable", "run", "()V", true));
                } else if (method.name.startsWith("lambda$create$")) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 3));
                    body.add(new VarInsnNode(Opcodes.ILOAD, 0));
                    body.add(new VarInsnNode(Opcodes.ILOAD, 1));
                    body.add(new VarInsnNode(Opcodes.ALOAD, 2));
                    body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWO_VULKAN, "braidCreateWindow", "(IILjava/lang/String;)J"));
                    body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "org/apache/commons/lang3/mutable/MutableLong", "setValue", "(J)V"));
                } else if (method.name.startsWith("lambda$recreateLocalFbo$")) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    body.add(new FieldInsnNode(Opcodes.GETFIELD, targetClass.name, "handle", "J"));
                    body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWO_VULKAN, "braidResize", "(J)V"));
                } else if (method.name.startsWith("lambda$endRendering$")) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    body.add(new FieldInsnNode(Opcodes.GETFIELD, targetClass.name, "handle", "J"));
                    body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    body.add(new FieldInsnNode(Opcodes.GETFIELD, targetClass.name, "remoteTarget", "Lcom/mojang/blaze3d/pipeline/TextureTarget;"));
                    body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWO_VULKAN, "braidPresent", "(JLcom/mojang/blaze3d/pipeline/RenderTarget;)V"));
                } else continue;
                body.add(new InsnNode(Opcodes.RETURN));
                method.instructions.insert(vulkanReturn(body));
                method.maxStack = Math.max(method.maxStack, 4);
            }
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanMelinoe")) {
            boolean companion = targetClass.name.endsWith("$Companion");
            for (MethodNode method : targetClass.methods) {
                for (AbstractInsnNode insn : method.instructions)
                    if (insn instanceof MethodInsnNode call && call.owner.startsWith("org/lwjgl/nanovg/NanoVG") && MELINOE_NVG.contains(call.name + call.desc))
                        call.owner = MELINOE_VULKAN;

                if ((method.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)) != Opcodes.ACC_PUBLIC || method.name.equals("<init>")
                        || (companion ? !method.name.equals("draw") : MELINOE_KEEP.contains(method.name)))
                    continue;
                method.instructions.insert(vulkanReturn(melinoeVulkan(targetClass.name, method)));
                method.maxStack = Math.max(method.maxStack, (Type.getArgumentsAndReturnSizes(method.desc) >> 2) + 1);
            }
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanShine")) {
            for (MethodNode method : targetClass.methods)
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (!(insn instanceof MethodInsnNode call)) continue;
                    else
                        if (call.name.equals("resolveDirectStateAccess") && method.name.equals("ensureAttachment"))
                            method.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESTATIC, SHINE_VULKAN, "attachmentGate", "(Ljava/lang/Object;)Ljava/lang/Object;"));
                        else
                            if (call.owner.equals("org/lwjgl/opengl/GL20") && SHINE_GL.contains(call.name + call.desc))
                                call.owner = SHINE_VULKAN;
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanReflex")) {
            for (MethodNode method : targetClass.methods)
                for (AbstractInsnNode insn : method.instructions)
                    if (insn instanceof MethodInsnNode call && call.owner.startsWith("org/lwjgl/opengl/GL3") && REFLEX_GL.contains(call.name + call.desc))
                        call.owner = REFLEX_VULKAN;
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanBackendListImGui")) {
            for (MethodNode method : targetClass.methods) {
                if (!mergedFrom(method).startsWith("com.moulberry."))
                    continue;
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (insn instanceof MethodInsnNode call && isMoulberryGl(call))
                        call.owner = MOULBERRY_VULKAN;
                if (method.name.contains("afterMainBlit") && method.desc.endsWith(")V"))
                    method.instructions.insert(vulkanReturn(new InsnNode(Opcodes.RETURN)));
            }
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanImGui")) {
            String mod = targetClass.name.startsWith("com/moulberry/flashback/") ? "flashback" : "axiom";
            for (MethodNode method : targetClass.methods) {
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (!(insn instanceof MethodInsnNode call)) continue;
                    else if (call.name.equals(GL_ID) && call.owner.equals(GL_TEXTURE)) {
                        if (call.getPrevious() instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST) method.instructions.remove(cast);
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "textureId", "(Ljava/lang/Object;)I"));
                    } else if (isMoulberryGl(call)) {
                        call.owner = MOULBERRY_VULKAN;
                        if (call.name.equals("glCullFace") && method.name.equals("setupPipeline"))
                            for (AbstractInsnNode ret : method.instructions.toArray())
                                if (ret.getOpcode() == Opcodes.ARETURN) {
                                    method.instructions.insertBefore(ret, new InsnNode(Opcodes.DUP));
                                    method.instructions.insertBefore(ret, new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "tagCullFace", "(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"));
                                }
                    }

                if (method.name.equals("bindDepth") && method.desc.equals("(" + RENDER_TARGET + ")V"))
                    method.instructions.insert(vulkanReturn(new VarInsnNode(Opcodes.ALOAD, 0),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "bindDepth", "(Ljava/lang/Object;)V"), new InsnNode(Opcodes.RETURN)));

                if (method.name.equals("readDepth") && method.desc.equals("(" + RENDER_TARGET + "IIII)Ljava/util/concurrent/CompletableFuture;"))
                    method.instructions.insert(vulkanReturn(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ILOAD, 1),
                            new VarInsnNode(Opcodes.ILOAD, 2), new VarInsnNode(Opcodes.ILOAD, 3), new VarInsnNode(Opcodes.ILOAD, 4),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "readDepth", "(Ljava/lang/Object;IIII)Ljava/util/concurrent/CompletableFuture;"),
                            new InsnNode(Opcodes.ARETURN)));

                if (targetClass.name.endsWith("/exporting/SaveableFramebuffer")) {
                    String gpuTexture = "Lcom/mojang/renderpearl/api/textures/GpuTexture;";
                    if (method.name.equals("startDownload") && method.desc.equals("(" + gpuTexture + "II)V"))
                        method.instructions.insert(vulkanReturn(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ALOAD, 1),
                                new VarInsnNode(Opcodes.ILOAD, 2), new VarInsnNode(Opcodes.ILOAD, 3),
                                new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "startDownload", "(Ljava/lang/Object;" + gpuTexture + "II)V"),
                                new InsnNode(Opcodes.RETURN)));
                    else
                        if (method.name.equals("finishDownload") && method.desc.startsWith("(II)L"))
                            method.instructions.insert(vulkanReturn(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ILOAD, 1), new VarInsnNode(Opcodes.ILOAD, 2),
                                    new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "finishDownload", "(Ljava/lang/Object;II)Ljava/lang/Object;"),
                                    new TypeInsnNode(Opcodes.CHECKCAST, Type.getReturnType(method.desc).getInternalName()), new InsnNode(Opcodes.ARETURN)));
                        else
                            if (method.name.equals("close") && method.desc.equals("()V"))
                                method.instructions.insert(vulkanReturn(new VarInsnNode(Opcodes.ALOAD, 0),
                                        new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "closeDownload", "(Ljava/lang/Object;)V")));
                }

                if (targetClass.name.endsWith("/CustomImGuiImplGl3")) {
                    InsnList body = moulberryRenderer(mod, method);
                    if (body != null)
                        method.instructions.insert(vulkanReturn(body));
                }
            }
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanJourneyMap")) {
            for (MethodNode method : targetClass.methods)
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (insn instanceof MethodInsnNode call && call.name.equals(GL_ID) && call.owner.equals(GL_TEXTURE)
                            && call.getPrevious() instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST) {
                                method.instructions.remove(cast);
                                method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/polydium/vulkan/VulkanActive", "textureId", "(Ljava/lang/Object;)I"));
                            }
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanXaeroWorldMap")) {
            int versions = 0, majors = 0, ignores = 0;
            for (MethodNode method : targetClass.methods)
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof Integer version && version >>> 16 == 2
                            && targetClass.name.equals("xaero/map/region/LeveledRegion") && (method.name.equals("saveCacheTextures") || method.name.equals("loadCacheTextures"))) {
                                method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, XAERO_VULKAN, "cacheVersion", "(I)I"));
                                versions++;
                            } else
                        if (insn.getOpcode() == Opcodes.ICONST_2 && method.name.equals("loadCacheTextures")
                                && insn.getNext().getOpcode() == Opcodes.IF_ICMPGT && insn.getNext().getNext().getOpcode() == Opcodes.ILOAD
                                && insn.getNext().getNext().getNext() instanceof IntInsnNode minor && minor.getOpcode() == Opcodes.BIPUSH
                                && minor.getNext().getOpcode() == Opcodes.IF_ICMPGT) {
                                    method.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, XAERO_VULKAN, "cacheMajor", "()I"));
                                    method.instructions.insert(minor, new MethodInsnNode(Opcodes.INVOKESTATIC, XAERO_VULKAN, "cacheMinor", "(I)I"));
                                    majors++;
                                } else
                            if (insn instanceof MethodInsnNode level && level.name.equals("getLevel") && method.name.equals("readCacheData")
                                    && level.getNext().getOpcode() == Opcodes.IFNE && level.getNext().getNext().getNext().getOpcode() == Opcodes.IFEQ) {
                                        LabelNode blank = new LabelNode();
                                        method.instructions.insert(level.getNext().getNext().getNext(), blank);
                                        InsnList old = new InsnList();
                                        old.add(new VarInsnNode(Opcodes.ILOAD, 2));
                                        old.add(new MethodInsnNode(Opcodes.INVOKESTATIC, XAERO_VULKAN, "ignoreCache", "(I)Z"));
                                        old.add(new JumpInsnNode(Opcodes.IFNE, blank));
                                        method.instructions.insertBefore(level.getPrevious(), old);
                                        ignores++;
                                    }
            if (targetClass.name.equals("xaero/map/region/LeveledRegion"))
                LoggerFactory.getLogger("polydium/vulkan").info("Patched Xaero's World Map cache version ({} versions, {} major checks)", versions, majors);
            else
                if (targetClass.name.equals("xaero/map/region/texture/RegionTexture"))
                    LoggerFactory.getLogger("polydium/vulkan").info("Patched Xaero's World Map cache reader ({} sites)", ignores);
            return;
        }

        if (mixinClassName.endsWith("MixinVulkanEssential") || mixinClassName.endsWith("MixinVulkanUniversalCraft")) {
            boolean universalCraft = targetClass.name.contains("/universal/render/");
            for (MethodNode method : targetClass.methods) {
                boolean guiSetup = targetClass.name.equals("gg/essential/util/GuiRenderSetupKt");
                for (AbstractInsnNode insn : method.instructions.toArray())
                    if (!(insn instanceof MethodInsnNode call)) continue;
                    else
                        if (!guiSetup && call.name.equals("isZZeroToOne") && call.owner.equals("gg/essential/util/GuiEssentialPlatform"))
                            method.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "isZZeroToOne", "(Z)Z"));
                        else
                            if (guiSetup && call.owner.equals("org/joml/Matrix4f") && call.name.equals("get") && call.desc.equals("(Ljava/nio/ByteBuffer;)Ljava/nio/ByteBuffer;"))
                                method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "guiProjection", "(Lorg/joml/Matrix4f;Ljava/nio/ByteBuffer;)Ljava/nio/ByteBuffer;"));

                InsnList body = universalCraft ? universalCraftVulkan(targetClass.name, method) : essentialVulkan(targetClass.name, method);
                if (body == null) continue;
                InsnList guard = new InsnList();
                LabelNode proceed = new LabelNode();
                guard.add(new FieldInsnNode(Opcodes.GETSTATIC, "org/polyfrost/polydium/vulkan/VulkanActive", "active", "Z"));
                guard.add(new JumpInsnNode(Opcodes.IFEQ, proceed));
                guard.add(body);
                guard.add(proceed);
                method.instructions.insert(guard);
            }
            return;
        }

        if (!mixinClassName.endsWith("MixinVulkanRenderAhead") && !mixinClassName.endsWith("MixinVulkanSodiumGuard"))
            return;

        for (MethodNode method : targetClass.methods) {
            if (!method.desc.endsWith(")V") || Arrays.stream(SODIUM_GL_HANDLERS).noneMatch(method.name::contains))
                continue;

            InsnList guard = new InsnList();
            LabelNode proceed = new LabelNode();
            guard.add(new FieldInsnNode(Opcodes.GETSTATIC, "org/polyfrost/polydium/vulkan/VulkanActive", "active", "Z"));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, proceed));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(proceed);
            method.instructions.insert(guard);
        }
    }

    // We compile against the unprefixed names, except on 26.4, whose only Sodium jar is prefixed. Sodium releases prefix different subsets of them
    // with sodium$ (26.3 and 26.4 all, 26.2 and 1.21.1 only the instance methods), so each call takes whichever name the installed Sodium has. Several mixins can share a target, so this runs more than once per class.
    public static void prefixSodiumWriterCalls(ClassNode targetClass, Set<String> writerMethods) {
        for (MethodNode method : targetClass.methods)
            for (AbstractInsnNode insn : method.instructions)
                if (insn instanceof MethodInsnNode call && call.owner.equals(SODIUM_WRITER) && !writerMethods.contains(call.name)
                        && !call.name.startsWith("sodium$") && writerMethods.contains("sodium$" + call.name))
                    call.name = "sodium$" + call.name;
    }

    private static volatile @Nullable Set<String> sodiumWriterMethods;

    private static Set<String> sodiumWriterMethods() {
        Set<String> names = sodiumWriterMethods;
        if (names != null) return names;
        names = new HashSet<>();
        try {
            for (MethodNode method : MixinService.getService().getBytecodeProvider().getClassNode(SODIUM_WRITER).methods)
                names.add(method.name);
        } catch (Exception ignored) {
            // best effort: a failure here only means the optional feature stays off
        }
        sodiumWriterMethods = names;
        return names;
    }

    private static final String OWO_VULKAN = "org/polyfrost/polydium/vulkan/OwoVulkan";
    private static final String OWO_GL_ENCODER = "io/wispforest/owo/mixin/ui/access/GlCommandEncoderAccessor";
    private static final String XAERO_VULKAN = "org/polyfrost/polydium/vulkan/XaeroVulkan";
    private static final String UC_VULKAN = "org/polyfrost/polydium/vulkan/UniversalCraftVulkan";
    private static final String SHINE_VULKAN = "org/polyfrost/polydium/vulkan/ShineVulkan";
    private static final Set<String> SHINE_GL = Set.of("glGetUniformLocation(ILjava/lang/CharSequence;)I", "glUniform1i(II)V", "glUniform4fv(ILjava/nio/FloatBuffer;)V");
    private static final String REFLEX_VULKAN = "org/polyfrost/polydium/vulkan/ReflexVulkan";
    private static final Set<String> REFLEX_GL = Set.of("glGenQueries()I", "glDeleteQueries(I)V", "glQueryCounter(II)V", "glGetQueryObjecti64(II)J",
            "glGetInteger64v(I[J)V", "glGetQueryiv(II[I)V", "glFinish()V");
    private static final String MOULBERRY_VULKAN = "org/polyfrost/polydium/vulkan/MoulberryVulkan";
    private static final Set<String> MOULBERRY_GL = Set.of("glGetInteger(I)I", "_glBindFramebuffer(II)V", "_viewport(IIII)V",
            "glGetIntegerv(I[I)V", "_bindTexture(I)V", "glTexParameteri(III)V", "_deleteTexture(I)V", "glCullFace(I)V", "glReadPixels(IIIIII[F)V",
            "glGenQueries()I", "glBeginQuery(II)V", "glEndQuery(I)V", "glGetQueryObjecti(II)I", "glDeleteQueries(I)V");

    private static boolean isMoulberryGl(MethodInsnNode call) {
        return (call.owner.startsWith("org/lwjgl/opengl/GL") || call.owner.equals("com/mojang/renderpearl/backend/opengl/GlStateManager"))
                && MOULBERRY_GL.contains(call.name + call.desc);
    }

    private static @Nullable InsnList moulberryRenderer(String mod, MethodNode method) {
        Type ret = Type.getReturnType(method.desc);
        InsnList body = new InsnList();
        switch (method.name + method.desc.substring(0, method.desc.indexOf(')') + 1)) {
            case "init()", "init(Ljava/lang/String;)", "newFrame()", "updateFontsTexture()", "destroyFontsTexture()" -> {
                body.add(new LdcInsnNode(mod));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, method.name, "(Ljava/lang/String;)V"));
            }
            case "shutdown()", "dispose()" -> {
                body.add(new LdcInsnNode(mod));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "destroyFontsTexture", "(Ljava/lang/String;)V"));
            }
            case "getTextureId(Lcom/mojang/renderpearl/api/textures/GpuTextureView;)" -> {
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "getTextureId", "(Ljava/lang/Object;)J"));
            }
            case "setSampleNearest(J)", "setSampleLinear(J)" -> {
                body.add(new VarInsnNode(Opcodes.LLOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, method.name, "(J)V"));
            }
            default -> {
                if (!method.name.equals("renderDrawData") || Type.getArgumentTypes(method.desc).length != 1)
                    return null;
                body.add(new LdcInsnNode(mod));
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MOULBERRY_VULKAN, "renderDrawData", "(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/Object;"));
                body.add(ret.getSort() == Type.VOID ? new InsnNode(Opcodes.POP) : new TypeInsnNode(Opcodes.CHECKCAST, ret.getInternalName()));
            }
        }
        if (ret.getSort() == Type.BOOLEAN)
            body.add(new InsnNode(Opcodes.ICONST_1));
        body.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        return body;
    }

    private static final String MELINOE_VULKAN = "org/polyfrost/polydium/vulkan/MelinoeVulkan";
    private static final String MELINOE_IMAGE = "Lme/melinoe/utils/ui/rendering/Image;";
    private static final Set<String> MELINOE_NVG = Set.of("nvgCreate(I)J", "nvgCreateImageRGBA(JIIILjava/nio/ByteBuffer;)I", "nvgDeleteImage(JI)V");
    private static final Set<String> MELINOE_KEEP = Set.of("createImage", "deleteImage", "devicePixelRatio", "getDefaultFont", "hasDrawableSize");
    private static final Set<String> MELINOE_NOOP = Set.of("beginFrame(FF)V", "endFrame()V", "createNVGImage(III)I", "image(IIIIIIIFFFFF)V");

    private static InsnList melinoeVulkan(String owner, MethodNode method) {
        InsnList body = new InsnList();
        Type ret = Type.getReturnType(method.desc);
        if (MELINOE_NOOP.contains(method.name + method.desc)) {
            if (ret.getSort() == Type.INT) body.add(new InsnNode(Opcodes.ICONST_0));
            body.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
            return body;
        }

        StringBuilder desc = new StringBuilder("(");
        int slot = 1;
        for (Type arg : Type.getArgumentTypes(method.desc)) {
            if (arg.getDescriptor().equals(MELINOE_IMAGE)) {
                body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                body.add(new VarInsnNode(Opcodes.ALOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, "getImage", "(" + MELINOE_IMAGE + ")I"));
                desc.append('I');
            } else {
                body.add(new VarInsnNode(arg.getOpcode(Opcodes.ILOAD), slot));
                boolean foreign = arg.getSort() == Type.OBJECT && !arg.getInternalName().startsWith("java/") && !arg.getInternalName().startsWith("net/minecraft/");
                desc.append(foreign ? "Ljava/lang/Object;" : arg.getDescriptor());
            }
            slot += arg.getSize();
        }
        body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MELINOE_VULKAN, method.name, desc.append(')').append(ret.getDescriptor()).toString()));
        body.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        return body;
    }

    private static InsnList vulkanReturn(AbstractInsnNode... body) {
        InsnList list = new InsnList();
        for (AbstractInsnNode insn : body)
            list.add(insn);
        return vulkanReturn(list);
    }

    private static InsnList vulkanReturn(InsnList body) {
        InsnList guard = new InsnList();
        LabelNode proceed = new LabelNode();
        guard.add(new FieldInsnNode(Opcodes.GETSTATIC, "org/polyfrost/polydium/vulkan/VulkanActive", "active", "Z"));
        guard.add(new JumpInsnNode(Opcodes.IFEQ, proceed));
        guard.add(body);
        guard.add(proceed);
        return guard;
    }

    private static String mergedFrom(MethodNode method) {
        for (List<AnnotationNode> annotations : Arrays.asList(method.visibleAnnotations, method.invisibleAnnotations))
            if (annotations != null)
                for (AnnotationNode annotation : annotations)
                    if (annotation.desc.equals("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;"))
                        for (int i = 0; i + 1 < annotation.values.size(); i += 2)
                            if (annotation.values.get(i).equals("mixin"))
                                return (String) annotation.values.get(i + 1);
        return "";
    }

    private static @Nullable InsnList universalCraftVulkan(String owner, MethodNode method) {
        String r = owner.substring(0, owner.lastIndexOf('/') + 1);
        InsnList body = new InsnList();
        switch (method.name + method.desc.replace(r, "")) {
            case "isZZeroToOne()Z" -> {
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "isZZeroToOne", "()Z"));
                body.add(new InsnNode(Opcodes.IRETURN));
            }
            case "maxTextureSize(LUGpuFormat;)I" -> {
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "maxTextureSize", "()I"));
                body.add(new InsnNode(Opcodes.IRETURN));
            }
            case "createGlTexture(Ljava/lang/String;LUGpuTexture$Usage;LUGpuFormatImpl;III)LUGpuTextureImpl;" -> {
                for (int slot = 0; slot <= 3; slot++) body.add(new VarInsnNode(Opcodes.ALOAD, slot));
                body.add(new VarInsnNode(Opcodes.ALOAD, 3));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuFormatImpl", "getInternalFormat", "()I"));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "textureFormat", "(I)Lcom/mojang/blaze3d/textures/TextureFormat;"));
                for (int slot = 4; slot <= 6; slot++) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, owner, "createB3DTexture",
                        "(Ljava/lang/String;L" + r + "UGpuTexture$Usage;L" + r + "UGpuFormatImpl;Lcom/mojang/blaze3d/textures/TextureFormat;III)L" + r + "UGpuTextureImpl;"));
                body.add(new InsnNode(Opcodes.ARETURN));
            }
            case "clearColor(LUGpuTexture;LURenderPassDescriptor$RenderArea;LURenderPassDescriptor$ClearColor;)V" -> {
                body.add(universalCraftMc(r, "UGpuTextureImpl", 1, "Lcom/mojang/renderpearl/api/textures/GpuTexture;"));
                for (String channel : new String[]{"getRed", "getGreen", "getBlue", "getAlpha"}) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 3));
                    body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "URenderPassDescriptor$ClearColor", channel, "()F"));
                }
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "clearColor", "(Lcom/mojang/renderpearl/api/textures/GpuTexture;FFFF)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "clearDepth(LUGpuTexture;LURenderPassDescriptor$RenderArea;D)V" -> {
                body.add(universalCraftMc(r, "UGpuTextureImpl", 1, "Lcom/mojang/renderpearl/api/textures/GpuTexture;"));
                body.add(new VarInsnNode(Opcodes.DLOAD, 3));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "clearDepth", "(Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "copyBufferToTexture(LUGpuBufferSlice;IIIILUGpuTexture;IIIIII)V" -> {
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuBufferSlice", "getBuffer", "()L" + r + "UGpuBuffer;"));
                body.add(new TypeInsnNode(Opcodes.CHECKCAST, r + "UGpuBufferImpl"));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuBufferImpl", "getMc", "()Lcom/mojang/renderpearl/api/buffers/GpuBuffer;"));
                for (String range : new String[]{"getOffset", "getSize"}) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuBufferSlice", range, "()J"));
                }
                for (int slot = 2; slot <= 5; slot++) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(universalCraftMc(r, "UGpuTextureImpl", 6, "Lcom/mojang/renderpearl/api/textures/GpuTexture;"));
                for (int slot = 7; slot <= 12; slot++) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "copyBufferToTexture",
                        "(Lcom/mojang/renderpearl/api/buffers/GpuBuffer;JJIIIILcom/mojang/renderpearl/api/textures/GpuTexture;IIIIII)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "copyTextureToTexture(LUGpuTexture;IIIILUGpuTexture;IIIIII)V" -> {
                body.add(universalCraftMc(r, "UGpuTextureImpl", 1, "Lcom/mojang/renderpearl/api/textures/GpuTexture;"));
                for (int slot = 2; slot <= 4; slot++) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(universalCraftMc(r, "UGpuTextureImpl", 6, "Lcom/mojang/renderpearl/api/textures/GpuTexture;"));
                for (int slot : new int[]{7, 8, 11, 12}) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "copyTextureToTexture",
                        "(Lcom/mojang/renderpearl/api/textures/GpuTexture;IIILcom/mojang/renderpearl/api/textures/GpuTexture;IIII)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "copyTextureToBuffer(LUGpuTexture;IILUGpuBufferSlice;IIIIIIII)V" -> {
                body.add(universalCraftMc(r, "UGpuTextureImpl", 1, "Lcom/mojang/renderpearl/api/textures/GpuTexture;"));
                body.add(new VarInsnNode(Opcodes.ILOAD, 2));
                body.add(new VarInsnNode(Opcodes.ILOAD, 3));
                body.add(new VarInsnNode(Opcodes.ALOAD, 4));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuBufferSlice", "getBuffer", "()L" + r + "UGpuBuffer;"));
                body.add(new TypeInsnNode(Opcodes.CHECKCAST, r + "UGpuBufferImpl"));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuBufferImpl", "getMc", "()Lcom/mojang/renderpearl/api/buffers/GpuBuffer;"));
                body.add(new VarInsnNode(Opcodes.ALOAD, 4));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuBufferSlice", "getOffset", "()J"));
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new TypeInsnNode(Opcodes.CHECKCAST, r + "UGpuTextureImpl"));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuTextureImpl", "getFormat", "()L" + r + "UGpuFormatImpl;"));
                body.add(new InsnNode(Opcodes.DUP));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuFormatImpl", "getComponentCount", "()I"));
                body.add(new InsnNode(Opcodes.SWAP));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + "UGpuFormatImpl", "getComponentByteSize", "()I"));
                body.add(new InsnNode(Opcodes.IMUL));
                for (int slot : new int[]{5, 6, 7, 9, 10, 11}) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "copyTextureToBuffer",
                        "(Lcom/mojang/renderpearl/api/textures/GpuTexture;IILcom/mojang/renderpearl/api/buffers/GpuBuffer;JIIIIIII)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "glFenceSync(II)Ljava/lang/Long;" -> {
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "fenceCreate", "()J"));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Long", "valueOf", "(J)Ljava/lang/Long;"));
                body.add(new InsnNode(Opcodes.ARETURN));
            }
            case "glClientWaitSync(JIJ)I" -> {
                body.add(new VarInsnNode(Opcodes.LLOAD, 0));
                body.add(new VarInsnNode(Opcodes.LLOAD, 3));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "fenceWait", "(JJ)I"));
                body.add(new InsnNode(Opcodes.IRETURN));
            }
            case "glDeleteSync(J)V" -> {
                body.add(new VarInsnNode(Opcodes.LLOAD, 0));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, UC_VULKAN, "fenceDelete", "(J)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            default -> {
                return null;
            }
        }
        return body;
    }

    private static InsnList universalCraftMc(String r, String impl, int slot, String mcDesc) {
        InsnList list = new InsnList();
        list.add(new VarInsnNode(Opcodes.ALOAD, slot));
        list.add(new TypeInsnNode(Opcodes.CHECKCAST, r + impl));
        list.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, r + impl, "getMc", "()" + mcDesc));
        return list;
    }

    private static final String ESSENTIAL_VULKAN = "org/polyfrost/polydium/vulkan/EssentialVulkan";
    private static final String MC_TEXTURE = "Lcom/mojang/renderpearl/api/textures/GpuTexture;";

    private static @Nullable InsnList essentialVulkan(String owner, MethodNode method) {
        InsnList body = new InsnList();
        switch (owner.substring(owner.lastIndexOf('/') + 1) + "." + method.name + method.desc) {
            case "MinecraftWindowedTextureProviderKt.makeUploadBackend()Lgg/essential/gui/screenshot/providers/UploadBackend;" -> {
                String backend = "gg/essential/gui/screenshot/providers/NotAsyncUploadBackend";
                body.add(new TypeInsnNode(Opcodes.NEW, backend));
                body.add(new InsnNode(Opcodes.DUP));
                body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, backend, "<init>", "()V"));
                body.add(new InsnNode(Opcodes.ARETURN));
            }
            case "PixelBufferTexture.upload(Lgg/essential/gui/screenshot/downsampling/PixelBuffer;)V" -> {
                body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, "getGlTexture", "()" + MC_TEXTURE));
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "gg/essential/gui/screenshot/downsampling/PixelBuffer", "prepareDirectBuffer", "()Ljava/nio/ByteBuffer;"));
                for (String size : new String[]{"getImageWidth", "getImageHeight"}) {
                    body.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, size, "()I"));
                }
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "upload", "(" + MC_TEXTURE + "Ljava/nio/ByteBuffer;II)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "GpuTextureImpl.clearColor-EIFkdBU(I)V" -> {
                body.add(essentialB3d());
                for (String channel : new String[]{"getR", "getG", "getB", "getA"}) {
                    body.add(new VarInsnNode(Opcodes.ILOAD, 1));
                    body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "gg/essential/model/util/Color", channel + "-w2LRezQ", "(I)B"));
                }
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "clearColor", "(" + MC_TEXTURE + "BBBB)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "GpuTextureImpl.clearDepth(F)V" -> {
                body.add(essentialB3d());
                body.add(new VarInsnNode(Opcodes.FLOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "clearDepth", "(" + MC_TEXTURE + "F)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "GpuTextureImpl.copyFrom(Ljava/lang/Iterable;)V" -> {
                body.add(essentialB3d());
                body.add(new VarInsnNode(Opcodes.ALOAD, 1));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "copyFrom", "(" + MC_TEXTURE + "Ljava/lang/Iterable;)V"));
                body.add(new InsnNode(Opcodes.RETURN));
            }
            case "GpuTextureImpl.readPixelColors(IIII)Lgg/essential/util/image/bitmap/Bitmap;" -> {
                String bitmap = owner + "$ByteBufferBitmap";
                body.add(new TypeInsnNode(Opcodes.NEW, bitmap));
                body.add(new InsnNode(Opcodes.DUP));
                body.add(new VarInsnNode(Opcodes.ILOAD, 3));
                body.add(new VarInsnNode(Opcodes.ILOAD, 4));
                body.add(essentialB3d());
                for (int slot = 1; slot <= 4; slot++) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "readPixelColors", "(" + MC_TEXTURE + "IIII)Ljava/nio/ByteBuffer;"));
                body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, bitmap, "<init>", "(IILjava/nio/ByteBuffer;)V"));
                body.add(new InsnNode(Opcodes.ARETURN));
            }
            case "GpuTextureImpl.readPixelDepths(IIII)Ljava/nio/FloatBuffer;" -> {
                body.add(essentialB3d());
                for (int slot = 1; slot <= 4; slot++) body.add(new VarInsnNode(Opcodes.ILOAD, slot));
                body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ESSENTIAL_VULKAN, "readPixelDepths", "(" + MC_TEXTURE + "IIII)Ljava/nio/FloatBuffer;"));
                body.add(new InsnNode(Opcodes.ARETURN));
            }
            default -> {
                return null;
            }
        }
        return body;
    }

    private static InsnList essentialB3d() {
        InsnList list = new InsnList();
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "gg/essential/universal/UGraphics", "getPlatformAdapter", "()Lgg/essential/universal/render/UGpuPlatformAdapter;"));
        list.add(new VarInsnNode(Opcodes.ALOAD, 0));
        list.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "gg/essential/util/image/GpuTexture", "getUc", "()Lgg/essential/universal/render/UGpuTexture;"));
        list.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "gg/essential/universal/render/UGpuPlatformAdapter", "texture", "(Lgg/essential/universal/render/UGpuTexture;)" + MC_TEXTURE));
        return list;
    }

    private static final String CALLBACK_INFO = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo", CALLBACK_INFO_POOL = "org/polyfrost/polydium/client/perf/CallbackInfoPool";

    private static void shareTransitionRef(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof TypeInsnNode alloc) || alloc.getOpcode() != Opcodes.NEW || !alloc.desc.equals("java/lang/ref/WeakReference"))
                continue;
            AbstractInsnNode dup = alloc.getNext(), load = dup == null ? null : dup.getNext(), init = load == null ? null : load.getNext();
            if (dup == null || dup.getOpcode() != Opcodes.DUP || !(load instanceof VarInsnNode var) || var.getOpcode() != Opcodes.ALOAD || var.var != 1
                    || !(init instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESPECIAL
                    || !call.owner.equals("java/lang/ref/WeakReference") || !call.name.equals("<init>") || !call.desc.equals("(Ljava/lang/Object;)V"))
                continue;
            method.instructions.remove(alloc);
            method.instructions.remove(dup);
            method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/polydium/client/perf/TransitionRefShare",
                    "of", "(Ljava/lang/Object;)Ljava/lang/ref/WeakReference;"));
        }
    }

    private static final String ETF_SUBMIT_DATA = "traben/entity_texture_features/features/state/ETFSubmitData";
    private static final String ETF_SUBMIT_DATA_POOL = "org/polyfrost/polydium/client/perf/EtfSubmitDataPool";

    private static void poolEtfSubmitData(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof TypeInsnNode alloc) || alloc.getOpcode() != Opcodes.NEW || !alloc.desc.equals(ETF_SUBMIT_DATA))
                continue;

            AbstractInsnNode dup = alloc.getNext(), init = dup == null ? null : dup.getNext();
            if (dup == null || dup.getOpcode() != Opcodes.DUP || !(init instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESPECIAL
                    || !call.owner.equals(ETF_SUBMIT_DATA) || !call.name.equals("<init>") || !call.desc.equals("()V"))
                continue;

            LabelNode pooled = new LabelNode(), done = new LabelNode();
            InsnList before = new InsnList();
            before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ETF_SUBMIT_DATA_POOL, "acquire", "()Ljava/lang/Object;"));
            before.add(new InsnNode(Opcodes.DUP));
            before.add(new JumpInsnNode(Opcodes.IFNONNULL, pooled));
            before.add(new InsnNode(Opcodes.POP));
            method.instructions.insertBefore(alloc, before);

            InsnList after = new InsnList();
            after.add(new InsnNode(Opcodes.DUP));
            after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ETF_SUBMIT_DATA_POOL, "created", "(Ljava/lang/Object;)V"));
            after.add(new JumpInsnNode(Opcodes.GOTO, done));
            after.add(pooled);
            after.add(new TypeInsnNode(Opcodes.CHECKCAST, ETF_SUBMIT_DATA));
            after.add(done);
            method.instructions.insert(call, after);
        }
    }

    private static void poolCancellableCallbacks(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof TypeInsnNode alloc) || alloc.getOpcode() != Opcodes.NEW || !alloc.desc.equals(CALLBACK_INFO))
                continue;

            AbstractInsnNode dup = alloc.getNext(), id = dup.getNext(), flag = id.getNext(), init = flag.getNext(), store = init.getNext();
            if (dup.getOpcode() != Opcodes.DUP || !(id instanceof LdcInsnNode ldc) || !(ldc.cst instanceof String) || flag.getOpcode() != Opcodes.ICONST_1
                    || !(init instanceof MethodInsnNode ctor) || !ctor.name.equals("<init>") || !ctor.desc.equals("(Ljava/lang/String;Z)V")
                    || !(store instanceof VarInsnNode slot) || slot.getOpcode() != Opcodes.ASTORE)
                continue;

            MethodInsnNode check = null;
            int checks = 0;
            for (AbstractInsnNode other : method.instructions)
                if (other instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.name.equals("isCancelled")
                        && call.getPrevious() instanceof VarInsnNode load && load.getOpcode() == Opcodes.ALOAD && load.var == slot.var) {
                            check = call;
                            checks++;
                        }
            if (checks != 1)
                continue;

            method.instructions.remove(alloc);
            method.instructions.remove(dup);
            method.instructions.remove(flag);
            method.instructions.set(init, new MethodInsnNode(Opcodes.INVOKESTATIC, CALLBACK_INFO_POOL, "acquire", "(Ljava/lang/String;)L" + CALLBACK_INFO + ";"));
            method.instructions.set(check, new MethodInsnNode(Opcodes.INVOKESTATIC, CALLBACK_INFO_POOL, "release", "(L" + CALLBACK_INFO + ";)Z"));
        }
    }

    private static void fixBitMaskEqualsOne(MethodNode method) {
        Set<Integer> masks = new HashSet<>();
        for (AbstractInsnNode insn : method.instructions)
            if (insn.getOpcode() == Opcodes.ISHL && insn.getNext() instanceof VarInsnNode store && store.getOpcode() == Opcodes.ISTORE)
                masks.add(store.var);

        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() != Opcodes.IAND || !(insn.getPrevious() instanceof VarInsnNode mask) || mask.getOpcode() != Opcodes.ILOAD || !masks.contains(mask.var))
                continue;
            AbstractInsnNode one = insn.getNext();
            if (one == null || one.getOpcode() != Opcodes.ICONST_1 || !(one.getNext() instanceof JumpInsnNode jump) || jump.getOpcode() != Opcodes.IF_ICMPNE)
                continue;
            method.instructions.remove(one);
            jump.setOpcode(Opcodes.IFEQ);
        }
    }

    private static void cacheThisLambdas(ClassNode owner, MethodNode method) {
        Type self = Type.getObjectType(owner.name);
        int index = 0;
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof InvokeDynamicInsnNode indy) || !indy.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                    || !indy.bsm.getName().equals("metafactory") || !Arrays.equals(Type.getArgumentTypes(indy.desc), new Type[]{self}))
                continue;

            String field = "polydium$lambda$" + method.name + "$" + index++;
            String type = Type.getReturnType(indy.desc).getDescriptor();
            owner.fields.add(new FieldNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, field, type, null, null));

            LabelNode have = new LabelNode(), done = new LabelNode();
            InsnList cached = new InsnList();
            cached.add(new InsnNode(Opcodes.DUP));
            cached.add(new FieldInsnNode(Opcodes.GETFIELD, owner.name, field, type));
            cached.add(new InsnNode(Opcodes.DUP));
            cached.add(new JumpInsnNode(Opcodes.IFNONNULL, have));
            cached.add(new InsnNode(Opcodes.POP));
            cached.add(new InsnNode(Opcodes.DUP));
            cached.add(new InvokeDynamicInsnNode(indy.name, indy.desc, indy.bsm, indy.bsmArgs));
            cached.add(new InsnNode(Opcodes.DUP_X1));
            cached.add(new FieldInsnNode(Opcodes.PUTFIELD, owner.name, field, type));
            cached.add(new JumpInsnNode(Opcodes.GOTO, done));
            cached.add(have);
            cached.add(new InsnNode(Opcodes.SWAP));
            cached.add(new InsnNode(Opcodes.POP));
            cached.add(done);
            method.instructions.insertBefore(indy, cached);
            method.instructions.remove(indy);
        }
    }

    private static void deferParticleCoreJoin(MethodNode method) {
        MethodInsnNode allOf = null, iterator = null;
        int allOfs = 0, iterators = 0;
        for (AbstractInsnNode insn : method.instructions) {
            if (!(insn instanceof MethodInsnNode call))
                continue;
            if (call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.equals("java/util/concurrent/CompletableFuture") && call.name.equals("allOf")) {
                allOf = call;
                allOfs++;
            } else if (call.getOpcode() == Opcodes.INVOKEINTERFACE && call.owner.equals("java/util/List") && call.name.equals("iterator") && call.desc.equals("()Ljava/util/Iterator;")) {
                iterator = call;
                iterators++;
            }
        }
        if (allOfs != 1 || iterators != 1)
            return;

        String overlap = "org/polyfrost/polydium/client/perf/ParticleTickOverlap";
        method.instructions.insertBefore(allOf, new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.set(allOf, new MethodInsnNode(Opcodes.INVOKESTATIC, overlap, "allOf", "([Ljava/util/concurrent/CompletableFuture;Ljava/lang/Object;)Ljava/util/concurrent/CompletableFuture;", false));
        method.instructions.insertBefore(iterator, new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.set(iterator, new MethodInsnNode(Opcodes.INVOKESTATIC, overlap, "iterator", "(Ljava/util/List;Ljava/lang/Object;)Ljava/util/Iterator;", false));
        trackParticleCoreTasks(method);
    }

    private static void trackParticleCoreTasks(MethodNode method) {
        String overlap = "org/polyfrost/polydium/client/perf/ParticleTickOverlap";
        boolean tracked = false;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.equals("java/util/concurrent/CompletableFuture")
                    && call.name.equals("supplyAsync") && call.desc.equals("(Ljava/util/function/Supplier;)Ljava/util/concurrent/CompletableFuture;")) {
                call.owner = overlap;
                tracked = true;
            }
        }
        if (!tracked)
            return;
        method.instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, overlap, "joinLaunched", "()V", false));
        for (TryCatchBlockNode block : method.tryCatchBlocks) {
            if (!"java/lang/Exception".equals(block.type))
                continue;
            AbstractInsnNode at = block.handler;
            while (at.getNext() != null && at.getNext().getOpcode() < 0)
                at = at.getNext();
            method.instructions.insert(at, new MethodInsnNode(Opcodes.INVOKESTATIC, overlap, "awaitWorkers", "()V", false));
        }
    }

    private static void lowerParticleCoreAsyncThreshold(MethodNode method) {
        List<MethodInsnNode> sizes = new ArrayList<>();
        List<VarInsnNode> entries = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            if (!(insn instanceof MethodInsnNode size) || !size.desc.equals("()I") || size.getNext() == null || size.getNext().getOpcode() != Opcodes.I2F)
                continue;
            AbstractInsnNode prev = size.getPrevious();
            if (prev != null && prev.getOpcode() == Opcodes.CHECKCAST)
                prev = prev.getPrevious();
            if (prev instanceof MethodInsnNode getValue && getValue.owner.equals("java/util/Map$Entry") && getValue.name.equals("getValue")
                    && getValue.getPrevious() instanceof VarInsnNode entry && entry.getOpcode() == Opcodes.ALOAD) {
                sizes.add(size);
                entries.add(entry);
            }
        }
        if (sizes.size() != 2) {
            LoggerFactory.getLogger("polydium/perf").warn("Particle Core's async tick has {} group size checks instead of 2, leaving its async threshold as is", sizes.size());
            return;
        }
        for (int i = 0; i < 2; i++) {
            InsnList adjust = new InsnList();
            adjust.add(new VarInsnNode(Opcodes.ALOAD, entries.get(i).var));
            adjust.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/polydium/client/perf/ParticleTickOverlap", "asyncSize", "(ILjava/util/Map$Entry;)I", false));
            method.instructions.insert(sizes.get(i), adjust);
        }
    }

    private static void chunkLoadDirtyOnce(ClassNode owner, MethodNode method) {
        InsnNode flag = null;
        for (AbstractInsnNode insn : method.instructions) {
            if (!(insn instanceof MethodInsnNode call) || !call.owner.equals(owner.name))
                continue;
            if (flag == null && call.desc.startsWith("(II") && call.desc.endsWith(";Z)V") && call.getPrevious() instanceof InsnNode prev && prev.getOpcode() == Opcodes.ICONST_1)
                flag = prev;
            else
                if (flag != null && call.desc.startsWith("(L") && call.desc.endsWith(";II)V")) {
                    InsnList toggle = new InsnList();
                    toggle.add(new FieldInsnNode(Opcodes.GETSTATIC, "org/polyfrost/polydium/client/PolydiumToggles", "chunkLoadDirtyOnce", "Z"));
                    toggle.add(new InsnNode(Opcodes.ICONST_1));
                    toggle.add(new InsnNode(Opcodes.IXOR));
                    method.instructions.insert(flag, toggle);
                    method.instructions.remove(flag);
                    return;
                }
        }
    }

    public static void gateExpandedCylindricalTraversal(ClassNode owner, MethodNode method) {
        String fog = "me/flashyreese/mods/sodiumextra/client/fog/FogDistanceHelper";
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof MethodInsnNode handler) || !handler.owner.equals(owner.name) || !handler.name.endsWith("allowExpandedCylindricalVerticalTraversal")
                    || !handler.desc.equals("(Lorg/spongepowered/asm/mixin/injection/invoke/arg/Args;)V"))
                continue;
            AbstractInsnNode pack = handler.getPrevious();
            while (pack instanceof InsnNode || pack instanceof VarInsnNode)
                pack = pack.getPrevious();
            if (!(pack instanceof MethodInsnNode of) || of.getOpcode() != Opcodes.INVOKESTATIC || !of.name.equals("of"))
                continue;
            AbstractInsnNode next = handler.getNext();
            while (next instanceof InsnNode || (next instanceof MethodInsnNode call && call.owner.equals(of.owner)))
                next = next.getNext();
            if (!(next instanceof MethodInsnNode neighbors) || !neighbors.name.equals("visitNeighbors")
                    || !Arrays.equals(Type.getArgumentTypes(neighbors.desc), Type.getArgumentTypes(of.desc)))
                continue;

            LabelNode plain = new LabelNode();
            InsnList gate = new InsnList();
            if (handler.getOpcode() == Opcodes.INVOKESTATIC) {
                Type[] params = Type.getArgumentTypes(method.desc);
                if ((method.access & Opcodes.ACC_STATIC) == 0 || params.length < 3 || !params[2].equals(Type.FLOAT_TYPE))
                    continue;
                gate.add(new VarInsnNode(Opcodes.FLOAD, 2));
                gate.add(new MethodInsnNode(Opcodes.INVOKESTATIC, fog, "isExpandedCylindricalCullDistance", "(F)Z", false));
                gate.add(new JumpInsnNode(Opcodes.IFEQ, plain));
            } else {
                String[] distances = {"searchDistanceRegular", "searchDistanceLocal"};
                if ((method.access & Opcodes.ACC_STATIC) != 0 || !Arrays.stream(distances).allMatch(name -> owner.fields.stream().anyMatch(field -> field.name.equals(name) && field.desc.equals("F"))))
                    continue;
                LabelNode run = new LabelNode();
                for (String name : distances) {
                    gate.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    gate.add(new FieldInsnNode(Opcodes.GETFIELD, owner.name, name, "F"));
                    gate.add(new MethodInsnNode(Opcodes.INVOKESTATIC, fog, "isExpandedCylindricalCullDistance", "(F)Z", false));
                    gate.add(new JumpInsnNode(Opcodes.IFNE, run));
                }
                gate.add(new JumpInsnNode(Opcodes.GOTO, plain));
                gate.add(run);
            }
            method.instructions.insertBefore(of, gate);
            method.instructions.insertBefore(neighbors, plain);
        }
    }

    private static void budgetLightTasks(ClassNode owner, MethodNode method) {
        if (owner.fields.stream().noneMatch(field -> field.name.equals("isClientSide") && field.desc.equals("Z")))
            return;

        String budget = "org/polyfrost/polydium/client/perf/ClientLightBudget";
        InsnList begin = new InsnList();
        begin.add(new VarInsnNode(Opcodes.ALOAD, 0));
        begin.add(new FieldInsnNode(Opcodes.GETFIELD, owner.name, "isClientSide", "Z"));
        begin.add(new MethodInsnNode(Opcodes.INVOKESTATIC, budget, "begin", "(Z)V"));
        method.instructions.insert(begin);

        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof MethodInsnNode call) || !call.name.equals("removeFirstTask") || !(call.owner.endsWith("$SimpleLightQueue") || call.owner.endsWith("$LightQueue")))
                continue;

            LabelNode take = new LabelNode(), done = new LabelNode();
            InsnList gate = new InsnList();
            gate.add(new VarInsnNode(Opcodes.ALOAD, 0));
            gate.add(new FieldInsnNode(Opcodes.GETFIELD, owner.name, "isClientSide", "Z"));
            gate.add(new MethodInsnNode(Opcodes.INVOKESTATIC, budget, "takeNext", "(Z)Z"));
            gate.add(new JumpInsnNode(Opcodes.IFNE, take));
            gate.add(new InsnNode(Opcodes.POP));
            gate.add(new InsnNode(Opcodes.ACONST_NULL));
            gate.add(new JumpInsnNode(Opcodes.GOTO, done));
            gate.add(take);
            method.instructions.insertBefore(call, gate);
            method.instructions.insert(call, done);
        }
    }

    private static void setRemoveLightSource(MethodNode method) {
        FieldInsnNode sources = null, toClear = null;
        boolean scans = false;
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETFIELD) {
                if (field.desc.equals("Ljava/util/Set;") && sources == null)
                    sources = field;
                else
                    if (field.desc.equals("Ljava/util/List;") && toClear == null)
                        toClear = field;
            } else if (insn instanceof MethodInsnNode call && call.name.equals("equals")) {
                scans = true;
            }
        }
        if (sources == null || toClear == null || !scans)
            return;
        LabelNode done = new LabelNode();
        InsnList fast = new InsnList();
        fast.add(new VarInsnNode(Opcodes.ALOAD, 0));
        fast.add(new FieldInsnNode(Opcodes.GETFIELD, sources.owner, sources.name, sources.desc));
        fast.add(new VarInsnNode(Opcodes.ALOAD, 1));
        fast.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Set", "remove", "(Ljava/lang/Object;)Z", true));
        fast.add(new JumpInsnNode(Opcodes.IFEQ, done));
        fast.add(new VarInsnNode(Opcodes.ALOAD, 0));
        fast.add(new FieldInsnNode(Opcodes.GETFIELD, toClear.owner, toClear.name, toClear.desc));
        fast.add(new VarInsnNode(Opcodes.ALOAD, 1));
        fast.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/List", "add", "(Ljava/lang/Object;)Z", true));
        fast.add(new InsnNode(Opcodes.POP));
        fast.add(done);
        fast.add(new InsnNode(Opcodes.RETURN));
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        method.localVariables = null;
        method.instructions.add(fast);
    }

    private static void precheckCallbacks(ClassNode owner, MethodNode method, String... handlerSuffixes) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (!(insn instanceof TypeInsnNode alloc) || alloc.getOpcode() != Opcodes.NEW || !alloc.desc.equals(CALLBACK_INFO + "Returnable"))
                continue;
            AbstractInsnNode store = alloc;
            for (int i = 0; i < 5 && store != null; i++)
                store = store.getNext();
            if (!(store instanceof VarInsnNode ci) || ci.getOpcode() != Opcodes.ASTORE)
                continue;
            AbstractInsnNode call = store.getNext();
            while (call instanceof VarInsnNode)
                call = call.getNext();
            if (!(call instanceof MethodInsnNode h) || !h.owner.equals(owner.name) || !(call.getPrevious() instanceof VarInsnNode last) || last.var != ci.var
                    || !(call.getNext() instanceof VarInsnNode reload) || reload.var != ci.var
                    || !(reload.getNext() instanceof MethodInsnNode check) || !check.name.equals("isCancelled")
                    || !(check.getNext() instanceof JumpInsnNode next) || next.getOpcode() != Opcodes.IFEQ)
                continue;
            String name = h.name;
            if (Arrays.stream(handlerSuffixes).noneMatch(name::endsWith))
                continue;
            MethodNode handler = owner.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(h.desc)).findFirst().orElse(null);
            InsnList precheck = handler == null ? null : copyEarlyReturns(handler, next.label);
            if (precheck == null)
                continue;
            method.instructions.insertBefore(alloc, precheck);
        }
    }

    private static @Nullable InsnList copyEarlyReturns(MethodNode handler, LabelNode skip) {
        if ((handler.access & Opcodes.ACC_STATIC) != 0)
            return null;
        Type[] args = Type.getArgumentTypes(handler.desc);
        int ciSlot = 1;
        for (int i = 0; i < args.length - 1; i++)
            ciSlot += args[i].getSize();
        List<AbstractInsnNode> prefix = new ArrayList<>();
        int end = -1;
        for (AbstractInsnNode insn : handler.instructions) {
            int op = insn.getOpcode();
            boolean read = (insn instanceof VarInsnNode var && op >= Opcodes.ILOAD && op <= Opcodes.ALOAD && var.var < ciSlot)
                    || op == Opcodes.GETSTATIC || op == Opcodes.GETFIELD || op == Opcodes.CHECKCAST || op == Opcodes.LDC
                    || (op >= Opcodes.ACONST_NULL && op <= Opcodes.ICONST_5)
                    || (insn instanceof MethodInsnNode m && op != Opcodes.INVOKESPECIAL && !m.owner.startsWith("org/spongepowered/"));
            boolean exit = op == Opcodes.RETURN || (insn instanceof JumpInsnNode && op != Opcodes.GOTO && op != Opcodes.JSR);
            if (op < 0) {
                if (insn instanceof LabelNode)
                    prefix.add(insn);
                continue;
            }
            if (!read && !exit)
                break;
            prefix.add(insn);
            if (exit)
                end = prefix.size();
        }
        if (end < 0)
            return null;
        List<AbstractInsnNode> kept = prefix.subList(0, end);
        Map<LabelNode, LabelNode> labels = new HashMap<>();
        for (AbstractInsnNode insn : kept)
            if (insn instanceof LabelNode label)
                labels.put(label, new LabelNode());
        LabelNode run = new LabelNode();
        InsnList out = new InsnList();
        for (AbstractInsnNode insn : kept) {
            if (insn.getOpcode() == Opcodes.RETURN)
                out.add(new JumpInsnNode(Opcodes.GOTO, skip));
            else
                if (insn instanceof JumpInsnNode jump)
                    out.add(new JumpInsnNode(jump.getOpcode(), labels.getOrDefault(jump.label, returnsAt(jump.label) ? skip : run)));
                else
                    out.add(insn.clone(labels));
        }
        out.add(run);
        return out;
    }

    private static boolean returnsAt(LabelNode label) {
        AbstractInsnNode insn = label;
        while (insn != null && insn.getOpcode() < 0)
            insn = insn.getNext();
        return insn != null && insn.getOpcode() == Opcodes.RETURN;
    }
}
