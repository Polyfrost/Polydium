package org.polyfrost.polydium.gl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * A linked program: Vulkan objects ready for pipeline creation, and everything OpenGL can ask about its interface.
 */
final class GlProgram {
    /**
     * Bytes per descriptor in the data the update template reads.
     */
    static final int DESCRIPTOR = 24;

    private static int nextId = 1;

    /**
     * Descriptors a shader reads through one binding. {@code slot} counts descriptors over the whole program.
     */
    static final class Resource {
        final String name;
        /**
         * VkDescriptorType.
         */
        final int type;
        final int binding, slot;
        /**
         * Per array element: texture unit, image unit, or buffer binding point.
         */
        final int[] points;
        /**
         * Texture target slot of a sampler, see {@link GlState}.
         */
        final int target;
        /**
         * Size of a block. For plain uniforms also where they start in {@link GlProgram#uniforms}, else -1.
         */
        final int size, uniforms;
        int stages;

        Resource(String name, int type, int binding, int slot, int count, int target, int size, int uniforms) {
            this.name = name;
            this.type = type;
            this.binding = binding;
            this.slot = slot;
            this.points = new int[count];
            this.target = target;
            this.size = size;
            this.uniforms = uniforms;
        }
    }

    /**
     * An active uniform. Plain ones have an offset into {@link GlProgram#uniforms} per stage that declares them, others
     * a resource. {@code block} is the index of the uniform block a member belongs to, -1 outside blocks.
     */
    static final class Uniform {
        final Spirv.Leaf leaf;
        final int block, location;
        final @Nullable Resource resource;
        final int kind, rows, columns;
        int[] offsets = {};

        Uniform(Spirv.Leaf leaf, int block, int location, @Nullable Resource resource) {
            this.leaf = leaf;
            this.block = block;
            this.location = location;
            this.resource = resource;
            int[] shape = Spirv.shape(leaf.glType());
            kind = shape[0];
            rows = shape[1];
            columns = shape[2];
        }
    }

    record Attribute(String name, int glType, int size, int location) {
    }

    final int name;
    /**
     * Unique, never reused. Part of the pipeline key.
     */
    final int id = nextId++;

    long vertexModule, geometryModule, fragmentModule, computeModule;
    long pipelineLayout, setLayout, updateTemplate;
    /**
     * Pipeline of a compute program, 0 until it is dispatched.
     */
    long computePipeline;
    int[] localSize = {1, 1, 1};

    /**
     * Bit per vertex attribute the program reads, with the scalar kind of each.
     */
    int inputs;
    final int[] inputKinds = new int[GlVertexArray.ATTRIBUTES];

    final List<Resource> resources = new ArrayList<>();
    int slots;

    boolean pushesDescriptors() {
        return slots <= Vk.maxPushDescriptors;
    }

    final List<Uniform> uniforms = new ArrayList<>();
    /**
     * Uniform per location, and which array element the location is.
     */
    Uniform[] byLocation = {};
    int[] elements = {};
    final Map<String, Integer> locations = new LinkedHashMap<>();
    final List<Attribute> attributes = new ArrayList<>();
    final List<Resource> uniformBlocks = new ArrayList<>(), storageBlocks = new ArrayList<>();
    final Map<String, Integer> outputs = new LinkedHashMap<>();

    /**
     * Native memory of all plain uniforms, one std140 block per stage.
     */
    long uniformData;
    int uniformSize;
    /**
     * Bumped by every glUniform* that changes a value.
     */
    int uniformVersion = 1;
    /**
     * What was last copied to the ring and where it went; owned by GlDraw.
     */
    int uploadedVersion;
    long uploadedBuffer, uploadedOffset, uploadedSerial;

    GlProgram(int name) {
        this.name = name;
    }
}
