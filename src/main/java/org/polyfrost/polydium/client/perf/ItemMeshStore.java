//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
//? if < 26.3
//import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

// The meshes of all item models, one after the other in one GPU buffer. Models are known by their list of quads.
final class ItemMeshStore {
    // 65536 texels is all OpenGL and Vulkan promise for a texel buffer
    static final int MAX_QUADS = 65536 / ItemMesh.QUAD_TEXELS;
    static final int MAX_MODELS = 4096;
    static final int SETTLED_FRAMES = 3;
    static final int SWEEP_FRAMES = 600;
    static final int UNUSED_FRAMES = 3600;
    // Once there is no room left
    static final int UNUSED_FRAMES_FULL = 60;

    // Replaced by tests
    interface Memory {
        void write(int firstQuad, int[] data);

        // Whatever is written next starts a new buffer
        void close();
    }

    private final Reference2ObjectOpenHashMap<List<BakedQuad>, ItemMesh> meshes = new Reference2ObjectOpenHashMap<>();
    private final ItemMesh overflow = new ItemMesh();
    private final Memory memory;
    private int usedQuads;
    private boolean full;

    ItemMeshStore(Memory memory) {
        this.memory = memory;
        this.overflow.reason = "too many models";
    }

    int modelCount() {
        return this.meshes.size();
    }

    int usedQuads() {
        return this.usedQuads;
    }

    // Not built before the model has been seen for a few frames: a mod that makes models as it goes would otherwise upload
    // new ones every frame.
    ItemMesh get(List<BakedQuad> quads, long frame) {
        ItemMesh mesh = this.meshes.get(quads);
        if (mesh == null) {
            if (this.meshes.size() >= MAX_MODELS) {
                this.meshes.values().removeIf(other -> other.lastSeen < frame - 1L);
                if (this.meshes.size() >= MAX_MODELS) {
                    return this.overflow;
                }
            }
            mesh = new ItemMesh();
            this.meshes.put(quads, mesh);
        }
        if (mesh.lastSeen != frame) {
            mesh.lastSeen = frame;
            if (mesh.reason == null) {
                mesh.markSprites();
            } else if (++mesh.frames >= SETTLED_FRAMES) {
                this.build(mesh, quads);
            }
        }
        return mesh;
    }

    private void build(ItemMesh mesh, List<BakedQuad> quads) {
        mesh.reason = ItemMesh.unsupported(quads);
        BakedQuad.MaterialInfo material = mesh.reason == null ? quads.get(0).materialInfo() : null;
        if (material != null) {
            mesh.plain = ItemMeshes.type(material.itemRenderType());
            mesh.reason = mesh.plain.reason();
        }
        if (mesh.reason == null && quads.size() > MAX_QUADS - this.usedQuads) {
            this.full = true;
            mesh.reason = "no room for its mesh";
        }
        if (mesh.reason != null) {
            // Looked at again after a while
            mesh.frames = -SWEEP_FRAMES;
            return;
        }
        mesh.bake(quads);
        mesh.glint = ItemMeshes.type(/*? if >= 26.3 {*/material.itemGlintRenderType()/*?} else {*//*RenderTypes.glint()*//*?}*/);
        this.place(mesh);
        mesh.markSprites();
    }

    private void place(ItemMesh mesh) {
        mesh.firstQuad = this.usedQuads;
        this.memory.write(mesh.firstQuad, mesh.data);
        this.usedQuads += mesh.quadCount;
    }

    // Between frames only: meshes move
    void sweep(long frame) {
        if (frame % SWEEP_FRAMES != 0) {
            return;
        }
        long unusedSince = frame - (this.full ? UNUSED_FRAMES_FULL : UNUSED_FRAMES);
        this.full = false;
        this.meshes.values().removeIf(mesh -> mesh.lastSeen < unusedSince);
        List<ItemMesh> kept = new ArrayList<>();
        int quads = 0;
        for (ItemMesh mesh : this.meshes.values()) {
            if (mesh.data != null) {
                kept.add(mesh);
                quads += mesh.quadCount;
            }
        }
        if (quads < this.usedQuads) {
            this.memory.close();
            this.usedQuads = 0;
            kept.forEach(this::place);
        }
    }

    void clear() {
        this.meshes.clear();
        this.usedQuads = 0;
        this.full = false;
        this.memory.close();
    }

    static final class Gpu implements Memory {
        private GpuBuffer buffer;

        GpuBuffer buffer() {
            return this.buffer;
        }

        @Override
        public void write(int firstQuad, int[] data) {
            if (this.buffer == null) {
                this.buffer = RenderSystem.getDevice().createBuffer(() -> "Polydium item meshes", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER, (long) MAX_QUADS * ItemMesh.QUAD_INTS * 4L);
            }
            ByteBuffer bytes = MemoryUtil.memAlloc(data.length * 4);
            try {
                bytes.asIntBuffer().put(data);
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.buffer.slice((long) firstQuad * ItemMesh.QUAD_INTS * 4L, bytes.remaining()), bytes);
            } finally {
                MemoryUtil.memFree(bytes);
            }
        }

        // The device destroys it only once the GPU is done with it
        @Override
        public void close() {
            if (this.buffer != null) {
                this.buffer.close();
                this.buffer = null;
            }
        }
    }
}
//?}
