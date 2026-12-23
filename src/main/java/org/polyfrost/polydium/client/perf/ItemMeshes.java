//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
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
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
//? if < 26.3 {
/*import java.util.Optional;
import java.util.OptionalDouble;
*///?}

// Draws items in the world from meshes that stay on the GPU, writing one small record per item per frame instead of every
// vertex. A world shows few items of many models each, so instancing per model would leave almost as many draws as there are
// items. All models share one buffer instead, and each record says which quads it draws: one draw per render type.
//
// A stack takes this path with all its layers or not at all: the GPU rounds positions differently than the CPU does, and
// layers may lie in one plane. ItemStackRenderState.submit opens a Stack, every item submit made inside is judged as it is
// constructed, and all submits exist before the first is prepared. Render thread only.
public final class ItemMeshes {
    // Below this the buffer and the extra draws cost more than the vertices they replace
    static final int MIN_QUADS = 512;

    private static final int CHUNK_INDICES = ItemMeshFrame.CHUNK_QUADS * 6;
    private static final int REPORT_ITEMS = 100;
    private static final long REPORT_NANOS = 10_000_000_000L;
    private static final int REPORTED_REASONS = 5;

    private static final String NOT_IN_WORLD = "hand or screen";
    private static final String TOO_FEW = "fewer than " + MIN_QUADS + " quads";
    private static final String[] SHADERS = {"shaders/core/item.vsh", "shaders/core/item.fsh"/*? if < 26.3 {*//*, "shaders/core/glint.vsh", "shaders/core/glint.fsh"*//*?}*/};
    // It only lets draws of one type be joined, which holds for the draws made here too
    private static final String IMMEDIATELY_FAST = "net.raphimc.immediatelyfast.";
    // It only notes which entity and item is being written, for shader packs
    private static final String IRIS_CONTEXT = "net.irisshaders.iris.mixin.entity_render_context.";
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");

    // On ItemFeatureRenderer.Submit
    public interface Part {
        void polydium$joinStack(Stack stack, int serial, ItemMesh mesh);

        Stack polydium$stack();

        int polydium$stackSerial();

        ItemMesh polydium$mesh();
    }

    // On RenderTypeFeatureRenderer
    public interface Renderer {
        ItemMeshFrame polydium$itemFrame();

        // Makes vanilla's draw for the type the current one
        ItemMeshFrame.Draw polydium$drawOf(RenderType type);
    }

    // Reused; the serial tells a stack's own submits from those of an earlier one
    public static final class Stack {
        private Stack outer;
        private int serial;
        private int layers;
        private int parts;
        private int quads;
        private Type type;
        private String reason;
    }

    record Type(RenderType renderType, String reason, RenderPipeline pipeline) {
    }

    private static final List<Stack> STACKS = new ArrayList<>();
    private static final List<ItemMeshFrame> FRAMES = new ArrayList<>();
    private static final Map<RenderType, Type> TYPES = new IdentityHashMap<>();
    private static final ItemMeshStore.Gpu GPU = new ItemMeshStore.Gpu();

    // Replaced by tests
    static ItemMeshStore store = new ItemMeshStore(GPU);
    static Predicate<RenderPipeline> compiler = InstancedPipelines::compiles;
    static LongSupplier clock = System::nanoTime;

    private static boolean on;
    private static boolean failed;
    static boolean closed;
    private static boolean announced;
    private static boolean drawing;
    // Why no item at all qualifies, or null
    private static String everything;
    private static String shaderPack;
    static String itemMixin;
    static int checkedEpoch = -1;
    private static long frame;
    private static int stacksUsed;
    private static int serials;
    private static Stack current;
    private static ItemMeshFrame preparing;
    private static int pendingItems;
    private static int pendingQuads;

    private static final Object2IntOpenHashMap<String> REASONS = new Object2IntOpenHashMap<>();
    static boolean reported;
    private static long reportSince;
    static int reportFrames;
    private static int frameNew;
    private static int frameOld;
    private static long totalNew;
    private static long totalOld;

    private ItemMeshes() {
    }

    // The toggle is read here only, so a live switch never splits a frame
    public static void beginFrame() {
        if (closed) {
            return;
        }
        if (on) {
            report();
        }
        on = PolydiumToggles.itemMeshes && !failed;
        current = null;
        stacksUsed = 0;
        pendingItems = 0;
        pendingQuads = 0;
        // Frames are only counted while on: with the switch off, meshes neither age nor move
        if (!on) {
            return;
        }
        frame++;
        if (checkedEpoch != ModelInstancing.epoch) {
            checkedEpoch = ModelInstancing.epoch;
            store.clear();
            TYPES.clear();
            shaderPack = ModelInstancing.shaderPack("item", SHADERS);
            if (itemMixin == null) {
                itemMixin = itemMixin();
            }
        }
        store.sweep(frame);
        everything = ModelInstancing.shaderPackInUse.getAsBoolean() ? ModelInstancing.SHADER_PACK : shaderPack != null ? shaderPack : itemMixin.isEmpty() ? null : itemMixin;
    }

    // Off until the next frame has checked the new shaders
    public static void resourcesReloaded() {
        on = false;
    }

    public static ItemMeshFrame newFrame() {
        ItemMeshFrame created = new ItemMeshFrame();
        FRAMES.add(created);
        return created;
    }

    // With the renderer, while the device is still there. Without a frame or a stack begun, nothing is created again.
    public static void close() {
        closed = true;
        on = false;
        drawing = false;
        current = null;
        preparing = null;
        FRAMES.forEach(ItemMeshFrame::close);
        FRAMES.clear();
        store.clear();
    }

    // Another mod's hooks in how items are written would not run on this path; empty if there are none we don't know
    static String itemMixin() {
        for (Class<?> type : new Class<?>[]{ItemFeatureRenderer.class, RenderTypeFeatureRenderer.class, RenderTypeFeatureRenderer.Group.class, ItemFeatureRenderer.Submit.class, BufferBuilder.class}) {
            for (Method method : type.getDeclaredMethods()) {
                MixinMerged merged = method.getAnnotation(MixinMerged.class);
                if (merged != null && !merged.mixin().startsWith(IMMEDIATELY_FAST) && !merged.mixin().startsWith(IRIS_CONTEXT) && !ModelInstancing.isKnown(merged.mixin()) && !DirectVertexBuffers.harmless(merged.mixin(), method)) {
                    LOGGER.info("Items are not drawn from GPU meshes: {} is modified by {}", type.getSimpleName(), merged.mixin());
                    return "item drawing modified by " + merged.mixin();
                }
            }
        }
        return "";
    }

    private static void fail(String what, Throwable cause) {
        if (!failed) {
            failed = true;
            LOGGER.error("Items are no longer drawn from GPU meshes this session: {}", what, cause);
        }
    }

    public static void beginStack(int layers) {
        // Asked again here: Iris may start its pack only as the level starts to render
        if (on && everything == null && ModelInstancing.shaderPackInUse.getAsBoolean()) {
            everything = ModelInstancing.SHADER_PACK;
        }
        // Once the report is out there is no reason left to look at items that all take the old path
        if (!on || everything != null && reported) {
            return;
        }
        if (stacksUsed == STACKS.size()) {
            STACKS.add(new Stack());
        }
        Stack stack = STACKS.get(stacksUsed++);
        stack.outer = current;
        stack.serial = ++serials;
        stack.layers = layers;
        stack.parts = 0;
        stack.quads = 0;
        stack.type = null;
        stack.reason = everything;
        current = stack;
    }

    public static void endStack() {
        Stack stack = current;
        if (stack == null) {
            return;
        }
        current = stack.outer;
        stack.outer = null;
        if (stack.parts == 0) {
            // Models of their own, such as shields and heads
            return;
        }
        if (stack.reason == null && stack.parts != stack.layers) {
            stack.reason = "layers drawn in different ways";
        }
        if (stack.reason == null) {
            pendingItems++;
            pendingQuads += stack.quads;
        } else if (stack.reason != NOT_IN_WORLD) {
            count(stack.reason, 1);
        }
    }

    // Every item submit, as it is constructed
    public static void submitted(ItemFeatureRenderer.Submit submit, Part part) {
        Stack stack = current;
        if (stack == null) {
            return;
        }
        stack.parts++;
        ItemDisplayContext context = submit.displayContext();
        if (context == ItemDisplayContext.GUI || context.firstPerson()) {
            stack.reason = NOT_IN_WORLD;
        } else if (stack.reason == null && submit.outlineColor() != 0) {
            stack.reason = "glowing outline";
        } else if (stack.reason == null && submit.foilType() == ItemStackRenderState.FoilType.SPECIAL) {
            stack.reason = "special glint";
        }
        if (stack.reason != null) {
            return;
        }
        ItemMesh mesh = mesh(submit);
        stack.reason = mesh == null ? "mesh failed to upload" : judge(submit, mesh, stack);
        if (stack.reason == null) {
            part.polydium$joinStack(stack, stack.serial, mesh);
        }
    }

    private static ItemMesh mesh(ItemFeatureRenderer.Submit submit) {
        try {
            return store.get(submit.quads(), frame);
        } catch (RuntimeException | LinkageError e) {
            fail("could not make a mesh", e);
            return null;
        }
    }

    private static String judge(ItemFeatureRenderer.Submit submit, ItemMesh mesh, Stack stack) {
        if (mesh.reason != null) {
            return mesh.reason;
        }
        boolean glint = submit.foilType() != ItemStackRenderState.FoilType.NONE;
        Type type = glint ? mesh.glint : mesh.plain;
        if (type.reason != null) {
            return type.reason;
        }
        // Drawn one type after the other, so layers in one plane could change places
        if (stack.type != null && stack.type != type) {
            return "layers of several render types";
        }
        stack.type = type;
        if (!ModelInstancing.isPlain(submit.pose().pose(), submit.pose().normal())) {
            return "unusual pose";
        }
        stack.quads += mesh.quadCount;
        return null;
    }

    static Type type(RenderType renderType) {
        Type type = TYPES.get(renderType);
        if (type == null) {
            RenderPipeline pipeline = InstancedPipelines.pipelineOf(renderType);
            String reason = null;
            if (renderType.isOutline() || renderType.sortOnUpload() || !ItemMeshPipelines.supports(pipeline)) {
                reason = (renderType.hasBlending() ? "translucent: " : "special render type: ") + (pipeline == null ? renderType : pipeline.getLocation().getPath());
            } else {
                pipeline = ItemMeshPipelines.meshed(pipeline);
                if (!compiles(pipeline)) {
                    reason = "pipeline failed to compile";
                }
            }
            type = new Type(renderType, reason, pipeline);
            TYPES.put(renderType, type);
        }
        return type;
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

    public static void beginPrepare() {
        preparing = null;
        drawing = on && !failed && pendingQuads >= MIN_QUADS;
    }

    // False if the item has to be written the old way
    public static boolean add(ItemFeatureRenderer.Submit submit, Renderer renderer) {
        Part part = (Part) (Object) submit;
        Stack stack = part.polydium$stack();
        if (!drawing || stack == null || stack.serial != part.polydium$stackSerial() || stack.reason != null) {
            return false;
        }
        ItemMesh mesh = part.polydium$mesh();
        write(submit, renderer, mesh, /*? if >= 26.3 {*/submit.foilType() == ItemStackRenderState.FoilType.NONE ? mesh.plain : mesh.glint/*?} else {*//*mesh.plain*//*?}*/);
        return true;
    }

    //? if < 26.3 {
    /*// Drawn over the items at exactly their depth, so it has to take the path the item took
    public static boolean addGlint(ItemFeatureRenderer.Submit submit, Renderer renderer) {
        Part part = (Part) (Object) submit;
        Stack stack = part.polydium$stack();
        if (!drawing || stack == null || stack.serial != part.polydium$stackSerial() || stack.reason != null) {
            return false;
        }
        if (submit.foilType() != ItemStackRenderState.FoilType.NONE) {
            write(submit, renderer, part.polydium$mesh(), part.polydium$mesh().glint);
        }
        return true;
    }
    *///?}

    private static void write(ItemFeatureRenderer.Submit submit, Renderer renderer, ItemMesh mesh, Type type) {
        preparing = renderer.polydium$itemFrame();
        ItemMeshFrame.Batch batch = preparing.find(type.renderType);
        if (batch == null) {
            batch = preparing.start(type.renderType, type.pipeline, renderer.polydium$drawOf(type.renderType));
        }
        batch.add(mesh, submit.pose().pose(), submit.lightCoords(), submit.overlayCoords(), submit.tintLayers());
    }

    // Outside render passes, next to vanilla's own upload
    public static void endPrepare() {
        if (preparing != null && !preparing.isEmpty()) {
            // Never has to grow inside the render pass
            RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(CHUNK_INDICES);
            preparing.upload(ModelInstancing.BUFFERS::acquire, (buffer, data) -> RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0L, data.remaining()), data));
            if (!announced) {
                announced = true;
                LOGGER.info("Drawing items from meshes on the GPU");
            }
        }
        if (drawing) {
            frameNew += pendingItems;
        } else if (pendingItems > 0) {
            count(TOO_FEW, pendingItems);
        }
        preparing = null;
        drawing = false;
        pendingItems = 0;
        pendingQuads = 0;
    }

    //? if >= 26.3 {
    public static void draw(ItemMeshFrame.Batch first, PreparedRenderType type, RenderPass renderPass) {
        //? if >= 26.4 {
        CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(first.pipeline, renderPass.activeSubpass());
        //?} else {
        /*CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(first.pipeline);
        *///?}
        if (compiled == null) {
            fail("could not compile " + first.pipeline.getLocation(), null);
            return;
        }
        renderPass.pushDebugGroup(() -> "Polydium item meshes " + type.name());
        renderPass.setPipeline(compiled);
        drawBatches(first, type, renderPass);
        renderPass.popDebugGroup();
    }
    //?} else {
    /*public static void draw(ItemMeshFrame.Batch first, PreparedRenderType type) {
        RenderTarget target = type.outputTarget().getRenderTarget();
        GpuTextureView color = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
        GpuTextureView depth = !target.useDepth ? null : RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView();
        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Polydium item meshes", color, Optional.empty(), depth, OptionalDouble.empty())) {
            renderPass.setPipeline(first.pipeline);
            drawBatches(first, type, renderPass);
        }
    }
    *///?}

    private static void drawBatches(ItemMeshFrame.Batch first, PreparedRenderType type, RenderPass renderPass) {
        ModelInstancing.bind(type, renderPass);
        renderPass.setUniform(ItemMeshPipelines.QUADS, GPU.buffer());
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        renderPass.setIndexBuffer(indices.getBuffer(CHUNK_INDICES), indices.type());
        for (ItemMeshFrame.Batch batch = first; batch != null; batch = batch.next) {
            renderPass.setVertexBuffer(0, batch.frame.buffer.slice(batch.firstByte, (long) batch.count * ItemMeshFrame.RECORD_BYTES));
            renderPass.drawIndexed(batch.mostQuads * 6, batch.count, 0, 0, 0);
        }
    }

    private static void count(String reason, int items) {
        frameOld += items;
        if (!reported) {
            REASONS.addTo(reason, items);
        }
    }

    // Once, about ten seconds after the first frame with many items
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
            if (drawn + left < REPORT_ITEMS) {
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
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT, "Items per frame over %d frames: %.1f drawn from meshes on the GPU, %.1f the old way; %d models with %d quads",
            reportFrames, totalNew / frames, totalOld / frames, store.modelCount(), store.usedQuads()));
        REASONS.object2IntEntrySet().stream()
            .sorted(Comparator.comparingInt((Object2IntMap.Entry<String> entry) -> entry.getIntValue()).reversed())
            .limit(REPORTED_REASONS)
            .forEach(entry -> text.append(String.format(Locale.ROOT, "; %.1f: %s", entry.getIntValue() / frames, entry.getKey())));
        return text.toString();
    }
}
//?}
