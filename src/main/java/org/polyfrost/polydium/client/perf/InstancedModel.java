package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Math;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.mixin.client.perf.ModelInstancingPartAccessor;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// One model's unposed vertices, and its parts as a flat list in drawing order. Parts with cubes own a slot, the index
// their vertices carry; writeMatrices fills one matrix per slot from the parts' current pose.
public final class InstancedModel {
    public static final int VERTEX_BYTES = 28;
    // Three rows of four floats
    public static final int MATRIX_BYTES = 48;

    private static final float UNIT = 0.0625F;
    private static final int FLOATS = 12;

    private final ModelPart[] parts;
    private final List<ModelPart.Cube>[] cubes;
    private final Map<String, ModelPart>[] children;
    private final int[] cubeCounts;
    private final int[] childCounts;
    private final int[] parents;
    // Index after the part's last descendant
    private final int[] ends;
    // First slot at or after the part; the part owns it if it has cubes
    private final int[] slots;
    private final float[] world;
    private final int slotCount;
    private final int vertexCount;

    private GpuBuffer vertexBuffer;
    long lastSeen;

    @SuppressWarnings("unchecked")
    private InstancedModel(List<Node> nodes) {
        int size = nodes.size();
        this.parts = new ModelPart[size];
        this.cubes = new List[size];
        this.children = new Map[size];
        this.cubeCounts = new int[size];
        this.childCounts = new int[size];
        this.parents = new int[size];
        this.ends = new int[size];
        this.slots = new int[size + 1];
        this.world = new float[size * FLOATS];
        int slot = 0;
        int vertices = 0;
        for (int i = 0; i < size; i++) {
            Node node = nodes.get(i);
            this.parts[i] = node.part;
            this.cubes[i] = cubes(node.part);
            this.children[i] = children(node.part);
            this.cubeCounts[i] = this.cubes[i].size();
            this.childCounts[i] = this.children[i].size();
            this.parents[i] = node.parent * FLOATS;
            this.ends[i] = node.end;
            this.slots[i] = slot;
            if (this.cubeCounts[i] > 0) {
                slot++;
            }
            for (ModelPart.Cube cube : this.cubes[i]) {
                vertices += cube.polygons.length * 4;
            }
        }
        this.slots[size] = slot;
        this.slotCount = slot;
        this.vertexCount = vertices;
    }

    private static final class Node {
        private final ModelPart part;
        private final int parent;
        private int end;

        private Node(ModelPart part, int parent) {
            this.part = part;
            this.parent = parent;
        }
    }

    // Why this model must be drawn the old way, or null
    public static String unsupported(ModelPart root) {
        // Exact classes only: Entity Model Features' own parts and cubes draw themselves differently
        if (root.getClass() != ModelPart.class) {
            return "custom model part";
        }
        for (ModelPart.Cube cube : cubes(root)) {
            if (cube.getClass() != ModelPart.Cube.class) {
                return "custom model cube";
            }
            for (ModelPart.Polygon polygon : cube.polygons) {
                if (polygon == null || polygon.vertices().length != 4) {
                    return "custom model cube";
                }
            }
        }
        for (ModelPart child : children(root).values()) {
            String reason = unsupported(child);
            if (reason != null) {
                return reason;
            }
        }
        return null;
    }

    public static InstancedModel of(ModelPart root) {
        List<Node> nodes = new ArrayList<>();
        collect(root, 0, nodes);
        return new InstancedModel(nodes);
    }

    private static void collect(ModelPart part, int parent, List<Node> nodes) {
        int index = nodes.size();
        Node node = new Node(part, parent);
        nodes.add(node);
        for (ModelPart child : children(part).values()) {
            collect(child, index, nodes);
        }
        node.end = nodes.size();
    }

    private static List<ModelPart.Cube> cubes(ModelPart part) {
        return ((ModelInstancingPartAccessor) (Object) part).polydium$cubes();
    }

    private static Map<String, ModelPart> children(ModelPart part) {
        return ((ModelInstancingPartAccessor) (Object) part).polydium$children();
    }

    public int slotCount() {
        return this.slotCount;
    }

    public int vertexCount() {
        return this.vertexCount;
    }

    public int indexCount() {
        return this.vertexCount / 4 * 6;
    }

    // False once another mod has added or removed cubes or children
    public boolean isCurrent() {
        for (int i = 0; i < this.parts.length; i++) {
            if (this.cubes[i].size() != this.cubeCounts[i] || this.children[i].size() != this.childCounts[i]) {
                return false;
            }
        }
        return true;
    }

    public void writeVertices(ByteBuffer out) {
        for (int i = 0; i < this.parts.length; i++) {
            for (ModelPart.Cube cube : this.cubes[i]) {
                for (ModelPart.Polygon polygon : cube.polygons) {
                    for (ModelPart.Vertex vertex : polygon.vertices()) {
                        out.putFloat(vertex.worldX()).putFloat(vertex.worldY()).putFloat(vertex.worldZ());
                        out.putFloat(vertex.u()).putFloat(vertex.v());
                        out.put(snorm(polygon.normal().x())).put(snorm(polygon.normal().y())).put(snorm(polygon.normal().z())).put((byte) 0);
                        out.putInt(this.slots[i]);
                    }
                }
            }
        }
    }

    private static byte snorm(float value) {
        return (byte) (Math.clamp(-1.0F, 1.0F, value) * 127.0F);
    }

    // Same transforms as ModelPart.render: an invisible part hides its children too, skipDraw only its own cubes. A hidden
    // slot gets a zero matrix, which collapses its faces to a point.
    public void writeMatrices(Matrix4fc pose, long address) {
        float[] w = this.world;
        int i = 0;
        while (i < this.parts.length) {
            ModelPart part = this.parts[i];
            if (!part.visible) {
                int end = this.ends[i];
                MemoryUtil.memSet(address + (long) this.slots[i] * MATRIX_BYTES, 0, (long) (this.slots[end] - this.slots[i]) * MATRIX_BYTES);
                i = end;
                continue;
            }

            float p00, p01, p02, p10, p11, p12, p20, p21, p22, p30, p31, p32;
            if (i == 0) {
                p00 = pose.m00();
                p01 = pose.m01();
                p02 = pose.m02();
                p10 = pose.m10();
                p11 = pose.m11();
                p12 = pose.m12();
                p20 = pose.m20();
                p21 = pose.m21();
                p22 = pose.m22();
                p30 = pose.m30();
                p31 = pose.m31();
                p32 = pose.m32();
            } else {
                int from = this.parents[i];
                p00 = w[from];
                p01 = w[from + 1];
                p02 = w[from + 2];
                p10 = w[from + 3];
                p11 = w[from + 4];
                p12 = w[from + 5];
                p20 = w[from + 6];
                p21 = w[from + 7];
                p22 = w[from + 8];
                p30 = w[from + 9];
                p31 = w[from + 10];
                p32 = w[from + 11];
            }

            float x = part.x * UNIT;
            float y = part.y * UNIT;
            float z = part.z * UNIT;
            p30 += p00 * x + p10 * y + p20 * z;
            p31 += p01 * x + p11 * y + p21 * z;
            p32 += p02 * x + p12 * y + p22 * z;

            if (part.xRot != 0.0F || part.yRot != 0.0F || part.zRot != 0.0F) {
                // By way of the same quaternion as vanilla: cosFromSin is imprecise near right angles, and
                // other formulas are off by a third of a millimetre there
                float halfX = part.xRot * 0.5F;
                float halfY = part.yRot * 0.5F;
                float halfZ = part.zRot * 0.5F;
                float sinX = Math.sin(halfX);
                float cosX = Math.cosFromSin(sinX, halfX);
                float sinY = Math.sin(halfY);
                float cosY = Math.cosFromSin(sinY, halfY);
                float sinZ = Math.sin(halfZ);
                float cosZ = Math.cosFromSin(sinZ, halfZ);
                float cc = cosY * cosZ;
                float ss = sinY * sinZ;
                float sc = sinY * cosZ;
                float cs = cosY * sinZ;
                float qw = cosX * cc + sinX * ss;
                float qx = sinX * cc - cosX * ss;
                float qy = cosX * sc + sinX * cs;
                float qz = cosX * cs - sinX * sc;
                float ww = qw * qw;
                float xx = qx * qx;
                float yy = qy * qy;
                float zz = qz * qz;
                float xy = qx * qy;
                float xz = qx * qz;
                float yz = qy * qz;
                float xw = qx * qw;
                float yw = qy * qw;
                float zw = qz * qw;
                float r00 = ww + xx - zz - yy;
                float r01 = 2.0F * (xy + zw);
                float r02 = 2.0F * (xz - yw);
                float r10 = 2.0F * (xy - zw);
                float r11 = yy - zz + ww - xx;
                float r12 = 2.0F * (yz + xw);
                float r20 = 2.0F * (xz + yw);
                float r21 = 2.0F * (yz - xw);
                float r22 = zz - yy - xx + ww;
                float q00 = p00 * r00 + p10 * r01 + p20 * r02;
                float q01 = p01 * r00 + p11 * r01 + p21 * r02;
                float q02 = p02 * r00 + p12 * r01 + p22 * r02;
                float q10 = p00 * r10 + p10 * r11 + p20 * r12;
                float q11 = p01 * r10 + p11 * r11 + p21 * r12;
                float q12 = p02 * r10 + p12 * r11 + p22 * r12;
                float q20 = p00 * r20 + p10 * r21 + p20 * r22;
                float q21 = p01 * r20 + p11 * r21 + p21 * r22;
                float q22 = p02 * r20 + p12 * r21 + p22 * r22;
                p00 = q00;
                p01 = q01;
                p02 = q02;
                p10 = q10;
                p11 = q11;
                p12 = q12;
                p20 = q20;
                p21 = q21;
                p22 = q22;
            }

            if (part.xScale != 1.0F || part.yScale != 1.0F || part.zScale != 1.0F) {
                p00 *= part.xScale;
                p01 *= part.xScale;
                p02 *= part.xScale;
                p10 *= part.yScale;
                p11 *= part.yScale;
                p12 *= part.yScale;
                p20 *= part.zScale;
                p21 *= part.zScale;
                p22 *= part.zScale;
            }

            if (this.childCounts[i] > 0) {
                int to = i * FLOATS;
                w[to] = p00;
                w[to + 1] = p01;
                w[to + 2] = p02;
                w[to + 3] = p10;
                w[to + 4] = p11;
                w[to + 5] = p12;
                w[to + 6] = p20;
                w[to + 7] = p21;
                w[to + 8] = p22;
                w[to + 9] = p30;
                w[to + 10] = p31;
                w[to + 11] = p32;
            }

            if (this.cubeCounts[i] > 0) {
                long out = address + (long) this.slots[i] * MATRIX_BYTES;
                if (part.skipDraw) {
                    MemoryUtil.memSet(out, 0, MATRIX_BYTES);
                } else {
                    MemoryUtil.memPutFloat(out, p00);
                    MemoryUtil.memPutFloat(out + 4L, p10);
                    MemoryUtil.memPutFloat(out + 8L, p20);
                    MemoryUtil.memPutFloat(out + 12L, p30);
                    MemoryUtil.memPutFloat(out + 16L, p01);
                    MemoryUtil.memPutFloat(out + 20L, p11);
                    MemoryUtil.memPutFloat(out + 24L, p21);
                    MemoryUtil.memPutFloat(out + 28L, p31);
                    MemoryUtil.memPutFloat(out + 32L, p02);
                    MemoryUtil.memPutFloat(out + 36L, p12);
                    MemoryUtil.memPutFloat(out + 40L, p22);
                    MemoryUtil.memPutFloat(out + 44L, p32);
                }
            }
            i++;
        }
    }

    public GpuBuffer vertexBuffer() {
        return this.vertexBuffer;
    }

    // Outside render passes only
    void upload() {
        ByteBuffer data = MemoryUtil.memAlloc(this.vertexCount * VERTEX_BYTES);
        try {
            this.writeVertices(data);
            data.flip();
            this.vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Polydium model mesh", GpuBuffer.USAGE_VERTEX, data);
        } finally {
            MemoryUtil.memFree(data);
        }
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(this.indexCount());
    }

    void close() {
        if (this.vertexBuffer != null) {
            this.vertexBuffer.close();
            this.vertexBuffer = null;
        }
    }
}
//?}
