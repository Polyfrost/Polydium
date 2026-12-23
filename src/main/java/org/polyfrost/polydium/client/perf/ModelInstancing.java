//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
//? if >= 26.3
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
//? if < 26.3 {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTextureView;
*///?}
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix3fc;
import org.joml.Matrix4fc;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.compat.Mods;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
//? if < 26.3 {
/*import java.util.Optional;
import java.util.OptionalDouble;
*///?}

// Draws mobs from meshes that stay on the GPU, writing one small matrix per body part per frame instead of every vertex.
//
// A mob takes this path with all its layers or not at all: the GPU rounds positions differently than the CPU does, and
// clothes lie exactly on the skin. EntityRenderDispatcher.submit opens a Mob, every model submit made inside is judged as
// it is constructed, and all submits exist before the first is prepared, so by then the answer covers the whole mob.
// Render thread only.
public final class ModelInstancing {
    // Below this the two buffers cost more than the vertices they replace
    static final int MIN_MOBS = 16;
    // 65536 texels is all OpenGL and Vulkan promise for a texel buffer
    static final int MAX_PARTS = 65536 / 3;

    private static final int SETTLED_FRAMES = 3;
    private static final int SWEEP_FRAMES = 600;
    private static final int UNUSED_FRAMES = 3600;
    private static final int REPORT_MOBS = 100;
    private static final long REPORT_NANOS = 10_000_000_000L;
    private static final int REPORTED_REASONS = 5;

    static final String SHADER_PACK = "shader pack in use";
    private static final String TOO_FEW = "fewer than " + MIN_MOBS + " mobs";
    private static final String[] SHADERS = {"shaders/core/entity.vsh", "shaders/core/entity.fsh"};
    // Xaero's only watches the one mob it draws for a radar icon, too few to be instanced
    private static final String[] KNOWN_MODEL_MIXINS = {"net.caffeinemc.mods.sodium.", "traben.", "dev.tr7zw.skinlayers.", "net.fabricmc.fabric.", "org.embeddedt.modernfix.", "xaero.common.mixin.MixinModelPart"};
    private static final boolean SKIN_LAYERS = Mods.loaded("skinlayers3d");
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");

    // On ModelFeatureRenderer.Submit
    public interface Layer {
        void polydium$joinMob(Mob mob, int serial);

        boolean polydium$isInstanced();
    }

    // On RenderTypeFeatureRenderer
    public interface Renderer {
        InstancedFrame polydium$instancedFrame();

        InstancedFrame.Draw polydium$currentDraw();

        RenderType polydium$currentType();
    }

    // On RenderType
    public interface TypeCache {
        Type polydium$instancedType();

        void polydium$setInstancedType(Type type);
    }

    // On Model
    public interface ModelCache {
        Mesh polydium$instancedMesh();

        void polydium$setInstancedMesh(Mesh mesh);
    }

    // Reused; the serial tells a mob's own submits from those of an earlier one
    public static final class Mob {
        private Mob outer;
        private int serial;
        private int models;
        private int parts;
        private String reason;
    }

    public record Type(int epoch, String reason, RenderPipeline pipeline) {
    }

    public static final class Mesh {
        private final int epoch;
        private String reason = "new model";
        private InstancedModel model;
        private long frame = -1L;
        private int frames;

        private Mesh(int epoch) {
            this.epoch = epoch;
        }
    }

    private static final List<Mob> MOBS = new ArrayList<>();
    private static final List<InstancedModel> UPLOADED = new ArrayList<>();
    private static final List<InstancedFrame> FRAMES = new ArrayList<>();
    // Also takes the buffers of ItemMeshes, so both wait on one fence
    static final FrameBufferPool<GpuBuffer> BUFFERS = new FrameBufferPool<>(
        size -> RenderSystem.getDevice().createBuffer(() -> "Polydium model instances", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER, size),
        () -> RenderSystem.getDevice().createCommandEncoder().createFence());

    // Replaced by tests
    static Predicate<RenderPipeline> compiler = InstancedPipelines::compiles;
    static Consumer<InstancedModel> uploader = InstancedModel::upload;
    static LongSupplier clock = System::nanoTime;
    static BooleanSupplier shaderPackInUse = IrisShaders::packInUse;

    private static boolean on;
    private static boolean failed;
    static boolean closed;
    private static boolean announced;
    private static boolean drawing;
    // Why no mob at all qualifies, or null
    private static String everything;
    private static String shaderPack;
    static String modelMixin;
    static int checkedEpoch = -1;
    static int epoch;
    private static Object etfManager;
    private static long frame;
    private static int mobsUsed;
    // Since the frame began, whether they qualify or not
    private static int mobsSeen;
    private static int serials;
    private static Mob current;
    private static InstancedFrame preparing;
    private static int pendingMobs;
    private static int pendingParts;

    private static final Object2IntOpenHashMap<String> REASONS = new Object2IntOpenHashMap<>();
    static boolean reported;
    private static long reportSince;
    static int reportFrames;
    private static int frameNew;
    private static int frameOld;
    private static long totalNew;
    private static long totalOld;

    private ModelInstancing() {
    }

    // The toggle is read here only, so a live switch never splits a frame
    public static void beginFrame() {
        if (closed) {
            return;
        }
        if (on) {
            report();
        }
        frame++;
        on = PolydiumToggles.modelInstancing && !failed;
        current = null;
        mobsUsed = 0;
        int seen = mobsSeen;
        mobsSeen = 0;
        pendingMobs = 0;
        pendingParts = 0;
        BUFFERS.endFrame();
        if (frame % SWEEP_FRAMES == 0) {
            closeMeshes(frame - UNUSED_FRAMES);
        }
        if (!on) {
            return;
        }
        if (EtfTextures.LOADED && EtfTextures.manager() != etfManager) {
            etfManager = EtfTextures.manager();
            epoch++;
        }
        if (checkedEpoch != epoch) {
            checkedEpoch = epoch;
            closeMeshes(Long.MAX_VALUE);
            shaderPack = shaderPack();
            if (modelMixin == null) {
                modelMixin = modelMixin();
            }
        }
        // Going by the last frame, so that a few mobs never compile a pipeline or upload a mesh
        String few = seen < MIN_MOBS ? TOO_FEW : null;
        everything = shaderPackInUse.getAsBoolean() ? SHADER_PACK : shaderPack != null ? shaderPack : modelMixin.isEmpty() ? few : modelMixin;
    }

    // Off until the next frame has checked the new shaders
    public static void resourcesReloaded() {
        epoch++;
        on = false;
    }

    public static InstancedFrame newFrame() {
        InstancedFrame instanced = new InstancedFrame();
        FRAMES.add(instanced);
        return instanced;
    }

    // With the renderer, while the device is still there. Without a frame or a mob begun, nothing is created again.
    public static void close() {
        closed = true;
        on = false;
        drawing = false;
        current = null;
        preparing = null;
        FRAMES.forEach(InstancedFrame::close);
        FRAMES.clear();
        closeMeshes(Long.MAX_VALUE);
        BUFFERS.close();
    }

    private static void closeMeshes(long unusedSince) {
        for (int i = UPLOADED.size() - 1; i >= 0; i--) {
            InstancedModel model = UPLOADED.get(i);
            if (model.lastSeen < unusedSince) {
                model.close();
                UPLOADED.remove(i);
            }
        }
    }

    private static String shaderPack() {
        return shaderPack("entity", SHADERS);
    }

    static String shaderPack(String kind, String... shaders) {
        for (String shader : shaders) {
            String pack = Minecraft.getInstance().getResourceManager().getResource(Identifier.withDefaultNamespace(shader)).map(Resource::sourcePackId).orElse("nothing");
            if (!pack.equals(BuiltInPackSource.VANILLA_ID)) {
                return kind + " shader from " + pack;
            }
        }
        return null;
    }

    // Another mod's hooks in these classes would not run on this path; empty if there are none we don't know
    static String modelMixin() {
        for (Class<?> type : new Class<?>[]{Model.class, ModelPart.class, ModelPart.Cube.class}) {
            for (Method method : type.getDeclaredMethods()) {
                MixinMerged merged = method.getAnnotation(MixinMerged.class);
                if (merged != null && !isKnown(merged.mixin()) && !DirectVertexBuffers.harmless(merged.mixin(), method)) {
                    LOGGER.info("Mobs are not drawn from GPU meshes: {} is modified by {}", type.getSimpleName(), merged.mixin());
                    return "models modified by " + merged.mixin();
                }
            }
        }
        return "";
    }

    static boolean isKnown(String mixin) {
        for (String known : KNOWN_MODEL_MIXINS) {
            if (mixin.startsWith(known)) {
                return true;
            }
        }
        return false;
    }

    private static void fail(String what, Throwable cause) {
        if (!failed) {
            failed = true;
            LOGGER.error("Mobs are no longer drawn from GPU meshes this session: {}", what, cause);
        }
    }

    public static void beginEntity(EntityRenderState state) {
        if (state instanceof LivingEntityRenderState) {
            mobsSeen++;
        }
        // Asked again here: Iris may start its pack only as the level starts to render
        if (on && everything == null && shaderPackInUse.getAsBoolean()) {
            everything = SHADER_PACK;
        }
        // Once the report is out there is no reason left to look at mobs that all take the old path
        if (!on || everything != null && reported) {
            return;
        }
        if (mobsUsed == MOBS.size()) {
            MOBS.add(new Mob());
        }
        Mob mob = MOBS.get(mobsUsed++);
        mob.outer = current;
        mob.serial = ++serials;
        mob.models = 0;
        mob.parts = 0;
        mob.reason = state instanceof LivingEntityRenderState ? everything : "not a mob";
        current = mob;
    }

    public static void endEntity(EntityRenderState state) {
        Mob mob = current;
        if (mob == null) {
            return;
        }
        current = mob.outer;
        mob.outer = null;
        if (mob.models == 0 || !(state instanceof LivingEntityRenderState)) {
            return;
        }
        if (mob.reason == null && pendingParts + mob.parts > MAX_PARTS) {
            mob.reason = "too many mobs";
        }
        if (mob.reason == null) {
            pendingParts += mob.parts;
            pendingMobs++;
        } else {
            count(mob.reason, 1);
        }
    }

    // Every model submit, as it is constructed
    public static void submitted(ModelFeatureRenderer.Submit<?> submit, Layer layer) {
        Mob mob = current;
        if (mob == null) {
            return;
        }
        layer.polydium$joinMob(mob, mob.serial);
        mob.models++;
        if (mob.reason == null) {
            mob.reason = judge(submit, mob);
        }
    }

    private static String judge(ModelFeatureRenderer.Submit<?> submit, Mob mob) {
        Type type = type(submit.renderType());
        if (type.reason != null) {
            return type.reason;
        }
        if (/*? if >= 26.3 {*/submit.uvMapping()/*?} else {*//*submit.sprite()*//*?}*/ != null || submit.sheetedDecalPose() != null) {
            return "remapped texture coordinates";
        }
        Mesh mesh = mesh(submit.model());
        if (mesh.reason != null) {
            return mesh.reason;
        }
        if (!isPlain(submit.pose().pose(), submit.pose().normal())) {
            return "unusual pose";
        }
        mob.parts += mesh.model.slotCount();
        return null;
    }

    public static boolean isInstanced(Mob mob, int serial) {
        return drawing && mob != null && mob.serial == serial && mob.reason == null;
    }

    private static Type type(RenderType renderType) {
        TypeCache cache = (TypeCache) renderType;
        Type type = cache.polydium$instancedType();
        if (type == null || type.epoch != epoch) {
            String reason = reason(renderType);
            RenderPipeline pipeline = null;
            if (reason == null) {
                pipeline = InstancedPipelines.instanced(InstancedPipelines.pipelineOf(renderType));
                if (!compiles(pipeline)) {
                    reason = "pipeline failed to compile";
                }
            }
            type = new Type(epoch, reason, pipeline);
            cache.polydium$setInstancedType(type);
        }
        return type;
    }

    static String reason(RenderType type) {
        if (type.isOutline()) {
            return "glowing outline";
        }
        RenderPipeline pipeline = InstancedPipelines.pipelineOf(type);
        if (pipeline == null || type.sortOnUpload() || !InstancedPipelines.supports(pipeline)) {
            return (type.hasBlending() ? "translucent layer: " : "special layer: ") + (pipeline == null ? type : pipeline.getLocation().getPath());
        }
        return EtfTextures.redraws(type) ? "emissive or enchanted texture" : null;
    }

    private static boolean compiles(RenderPipeline pipeline) {
        try {
            if (compiler.test(pipeline)) {
                return true;
            }
            fail("could not compile " + pipeline.getLocation(), null);
        } catch (RuntimeException e) {
            fail("could not compile " + pipeline.getLocation(), e);
        }
        return false;
    }

    // Looked up once per model and frame, and not built before the model has been seen for a few frames: a mod that creates
    // models as it goes would otherwise upload one each time.
    static Mesh mesh(Model<?> model) {
        ModelCache cache = (ModelCache) model;
        Mesh mesh = cache.polydium$instancedMesh();
        if (mesh == null || mesh.epoch != epoch) {
            mesh = new Mesh(epoch);
            cache.polydium$setInstancedMesh(mesh);
        }
        if (mesh.frame == frame) {
            return mesh;
        }
        mesh.frame = frame;
        if (mesh.model != null) {
            if (!mesh.model.isCurrent()) {
                mesh.model = null;
                mesh.frames = 0;
                mesh.reason = "model changed shape";
            } else {
                mesh.model.lastSeen = frame;
                if (mesh.model.vertexBuffer() == null) {
                    upload(mesh);
                }
            }
        } else if (++mesh.frames >= SETTLED_FRAMES) {
            InstancedModel built = null;
            mesh.reason = reason(model);
            if (mesh.reason == null) {
                built = InstancedModel.of(model.root());
                mesh.reason = built.vertexCount() == 0 ? "empty model" : null;
            }
            if (mesh.reason == null) {
                mesh.model = built;
                mesh.model.lastSeen = frame;
                upload(mesh);
            } else {
                // Looked at again after a while, in case a mod is done with it
                mesh.frames = -SWEEP_FRAMES;
            }
        }
        return mesh;
    }

    static String reason(Model<?> model) {
        // 3D Skin Layers attaches its meshes in setupAnim, after the choice is made
        if (SKIN_LAYERS && (model instanceof PlayerModel || model instanceof SkullModelBase)) {
            return "3D skin layers";
        }
        return InstancedModel.unsupported(model.root());
    }

    private static void upload(Mesh mesh) {
        try {
            uploader.accept(mesh.model);
            UPLOADED.add(mesh.model);
        } catch (RuntimeException e) {
            mesh.model.close();
            mesh.model = null;
            mesh.reason = "mesh failed to upload";
            fail("could not upload a model", e);
        }
    }

    // The shader derives normals from the position matrix. Holds for anything built with translate, rotate and scale.
    static boolean isPlain(Matrix4fc pose, Matrix3fc normal) {
        if (pose.m03() != 0.0F || pose.m13() != 0.0F || pose.m23() != 0.0F || pose.m33() != 1.0F) {
            return false;
        }
        float ax = pose.m11() * pose.m22() - pose.m12() * pose.m21();
        float ay = pose.m12() * pose.m20() - pose.m10() * pose.m22();
        float az = pose.m10() * pose.m21() - pose.m11() * pose.m20();
        float bx = pose.m21() * pose.m02() - pose.m22() * pose.m01();
        float by = pose.m22() * pose.m00() - pose.m20() * pose.m02();
        float bz = pose.m20() * pose.m01() - pose.m21() * pose.m00();
        float cx = pose.m01() * pose.m12() - pose.m02() * pose.m11();
        float cy = pose.m02() * pose.m10() - pose.m00() * pose.m12();
        float cz = pose.m00() * pose.m11() - pose.m01() * pose.m10();
        float side = Math.signum(pose.m00() * ax + pose.m01() * ay + pose.m02() * az);
        return side != 0.0F && sameDirection(side * ax, side * ay, side * az, normal.m00(), normal.m01(), normal.m02())
            && sameDirection(side * bx, side * by, side * bz, normal.m10(), normal.m11(), normal.m12())
            && sameDirection(side * cx, side * cy, side * cz, normal.m20(), normal.m21(), normal.m22());
    }

    private static boolean sameDirection(float ax, float ay, float az, float bx, float by, float bz) {
        float dot = ax * bx + ay * by + az * bz;
        return dot > 0.0F && dot * dot >= 0.9999F * (ax * ax + ay * ay + az * az) * (bx * bx + by * by + bz * bz);
    }

    public static void beginPrepare() {
        preparing = null;
        drawing = on && !failed && pendingMobs >= MIN_MOBS;
    }

    // After setupAnim, in place of writing the model's vertices. False if they have to be written after all: Entity Texture
    // Features swaps the render type of whole entities only as it is used.
    public static boolean add(ModelFeatureRenderer.Submit<?> submit, Renderer renderer, PoseStack poseStack, int light, int overlay, int color) {
        if (renderer.polydium$currentType() != submit.renderType()) {
            return false;
        }
        preparing = renderer.polydium$instancedFrame();
        preparing.add(renderer.polydium$currentDraw(), mesh(submit.model()).model, type(submit.renderType()).pipeline, poseStack.last().pose(), light, overlay, color);
        return true;
    }

    // Outside render passes, next to vanilla's own upload
    public static void endPrepare() {
        if (preparing != null && !preparing.isEmpty()) {
            preparing.upload(BUFFERS::acquire, (buffer, data) -> RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0L, data.remaining()), data));
            if (!announced) {
                announced = true;
                LOGGER.info("Drawing mobs from meshes on the GPU");
            }
        }
        if (drawing) {
            frameNew += pendingMobs;
        } else if (pendingMobs > 0) {
            count(TOO_FEW, pendingMobs);
        }
        preparing = null;
        drawing = false;
        pendingMobs = 0;
        pendingParts = 0;
    }

    //? if >= 26.3 {
    public static void draw(InstancedFrame instanced, InstancedFrame.Batch first, PreparedRenderType type, RenderPass renderPass) {
        //? if >= 26.4 {
        CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(first.pipeline, renderPass.activeSubpass());
        //?} else {
        /*CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(first.pipeline);
        *///?}
        if (compiled == null) {
            fail("could not compile " + first.pipeline.getLocation(), null);
            return;
        }
        renderPass.pushDebugGroup(() -> "Polydium instanced " + type.name());
        renderPass.setPipeline(compiled);
        drawBatches(instanced, first, type, renderPass);
        renderPass.popDebugGroup();
    }
    //?} else {
    /*public static void draw(InstancedFrame instanced, InstancedFrame.Batch first, PreparedRenderType type) {
        RenderTarget target = type.outputTarget().getRenderTarget();
        GpuTextureView color = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
        GpuTextureView depth = !target.useDepth ? null : RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView();
        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Polydium instanced models", color, Optional.empty(), depth, OptionalDouble.empty())) {
            renderPass.setPipeline(first.pipeline);
            drawBatches(instanced, first, type, renderPass);
        }
    }
    *///?}

    // What vanilla sets for the type besides its pipeline and vertices
    static void bind(PreparedRenderType type, RenderPass renderPass) {
        //? if < 26.4 {
        /*if (type.scissorState().enabled()) {
            renderPass.enableScissor(type.scissorState().x(), type.scissorState().y(), type.scissorState().width(), type.scissorState().height());
        }
        *///?}
        RenderSystem.bindDefaultUniforms(renderPass);
        renderPass.setUniform("DynamicTransforms", type.dynamicTransforms());
        for (PreparedRenderType.Texture texture : type.textures()) {
            renderPass./*? if >= 26.3 {*/setUniform/*?} else {*//*bindTexture*//*?}*/(texture.name(), texture.textureView(), texture.sampler());
        }
    }

    private static void drawBatches(InstancedFrame instanced, InstancedFrame.Batch first, PreparedRenderType type, RenderPass renderPass) {
        bind(type, renderPass);
        renderPass.setUniform(InstancedPipelines.PARTS, instanced.matrixBuffer);

        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        for (InstancedFrame.Batch batch = first; batch != null; batch = batch.next) {
            // Big enough since the mesh was uploaded; vanilla only ever grows it
            GpuBuffer indexBuffer = indices.getBuffer(batch.model.indexCount());
            renderPass.setIndexBuffer(indexBuffer, indices.type());
            renderPass.setVertexBuffer(0, batch.model.vertexBuffer().slice());
            renderPass.setVertexBuffer(1, instanced.instanceBuffer.slice(batch.firstByte, (long) batch.count * InstancedPipelines.INSTANCE_BYTES));
            renderPass.drawIndexed(batch.model.indexCount(), batch.count, 0, 0, 0);
        }
    }

    private static void count(String reason, int mobs) {
        frameOld += mobs;
        if (!reported) {
            REASONS.addTo(reason, mobs);
        }
    }

    // Once, about ten seconds after the first frame with many mobs
    private static void report() {
        int drawn = frameNew;
        int left = frameOld;
        frameNew = 0;
        frameOld = 0;
        if (reported) {
            return;
        }
        long now = clock.getAsLong();
        if (reportFrames == 0) {
            if (drawn + left < REPORT_MOBS) {
                REASONS.clear();
                return;
            }
            reportSince = now;
            totalNew = 0L;
            totalOld = 0L;
        }
        if (drawn + left > 0) {
            reportFrames++;
            totalNew += drawn;
            totalOld += left;
        }
        if (now - reportSince < REPORT_NANOS) {
            return;
        }
        reported = true;
        LOGGER.info(summary());
        REASONS.clear();
    }

    private static String summary() {
        double frames = reportFrames;
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT, "Mobs per frame over %d frames: %.1f drawn from meshes on the GPU, %.1f the old way", reportFrames, totalNew / frames, totalOld / frames));
        REASONS.object2IntEntrySet().stream()
            .sorted(Comparator.comparingInt((Object2IntMap.Entry<String> entry) -> entry.getIntValue()).reversed())
            .limit(REPORTED_REASONS)
            .forEach(entry -> text.append(String.format(Locale.ROOT, "; %.1f: %s", entry.getIntValue() / frames, entry.getKey())));
        return text.toString();
    }
}
//?}
