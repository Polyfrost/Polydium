package org.polyfrost.polydium.gl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

/**
 * One compiled shader stage: its SPIR-V words and what OpenGL can ask about its interface.
 */
final class Spirv {
    static final int UNIFORM_CONSTANT = 0, INPUT = 1, UNIFORM = 2, OUTPUT = 3, STORAGE_BUFFER = 12;
    static final int DIM_1D = 0, DIM_2D = 1, DIM_3D = 2, DIM_CUBE = 3, DIM_RECT = 4, DIM_BUFFER = 5;
    static final int FLOAT = 0, INT = 1, UINT = 2;
    static final String DEFAULT_BLOCK = "gl_DefaultUniformBlock";

    private static final int NAME = 5, MEMBER_NAME = 6, EXECUTION_MODE = 16, TYPE_INT = 21, TYPE_FLOAT = 22, TYPE_VECTOR = 23, TYPE_MATRIX = 24, TYPE_IMAGE = 25,
            TYPE_SAMPLED_IMAGE = 27, TYPE_ARRAY = 28, TYPE_RUNTIME_ARRAY = 29, TYPE_STRUCT = 30, TYPE_POINTER = 32, CONSTANT = 43, SPEC_CONSTANT = 50, VARIABLE = 59,
            DECORATE = 71, MEMBER_DECORATE = 72;
    private static final int BLOCK = 2, ARRAY_STRIDE = 6, MATRIX_STRIDE = 7, BUILT_IN = 11, LOCATION = 30, BINDING = 33, OFFSET = 35;
    private static final int LOCAL_SIZE = 17;

    /**
     * An interface variable. {@code decoration} is the index of its location or binding in {@link #words}.
     */
    record Variable(String name, int type, int storage, int decoration) {
    }

    /**
     * A plain value inside a block. {@code arrayStride} is 0 and {@code size} 1 outside arrays.
     */
    record Leaf(String name, int glType, int size, int offset, int arrayStride, int matrixStride) {
    }

    final int[] words;
    final List<Variable> variables = new ArrayList<>();
    final int[] localSize = {1, 1, 1};

    private final Map<Integer, String> names = new HashMap<>();
    private final Map<Long, String> memberNames = new HashMap<>();
    private final Map<Long, Integer> decorations = new HashMap<>(), memberDecorations = new HashMap<>();
    private final Map<Integer, int[]> types = new HashMap<>();
    private final Map<Integer, Integer> constants = new HashMap<>();

    Spirv(int[] words) {
        this.words = words;
        List<int[]> found = new ArrayList<>();
        for (int at = 5; at < words.length; at += Math.max(1, words[at] >>> 16)) {
            int count = words[at] >>> 16;
            switch (words[at] & 0xFFFF) {
                case NAME -> names.put(words[at + 1], text(at + 2));
                case MEMBER_NAME -> memberNames.put(key(words[at + 1], words[at + 2]), text(at + 3));
                case EXECUTION_MODE -> {
                    if (words[at + 2] == LOCAL_SIZE) System.arraycopy(words, at + 3, localSize, 0, 3);
                }
                case DECORATE -> decorations.put(key(words[at + 1], words[at + 2]), at + 3);
                case MEMBER_DECORATE -> memberDecorations.put(key(words[at + 1], words[at + 2]) << 8 | words[at + 3], at + 4);
                case TYPE_INT, TYPE_FLOAT, TYPE_VECTOR, TYPE_MATRIX, TYPE_IMAGE, TYPE_SAMPLED_IMAGE, TYPE_ARRAY, TYPE_RUNTIME_ARRAY, TYPE_STRUCT, TYPE_POINTER -> {
                    int[] type = new int[count];
                    System.arraycopy(words, at, type, 0, count);
                    type[0] &= 0xFFFF;
                    types.put(words[at + 1], type);
                }
                case CONSTANT, SPEC_CONSTANT -> constants.put(words[at + 2], words[at + 3]);
                case VARIABLE -> found.add(new int[]{words[at + 1], words[at + 2], words[at + 3]});
                default -> {
                }
            }
        }
        for (int[] variable : found) {
            int storage = variable[2], id = variable[1], type = types.get(variable[0])[3];
            if (storage != UNIFORM_CONSTANT && storage != INPUT && storage != UNIFORM && storage != OUTPUT && storage != STORAGE_BUFFER) continue;
            Integer decoration = decorations.get(key(id, storage == INPUT || storage == OUTPUT ? LOCATION : BINDING));
            if (decoration == null || decorations.containsKey(key(id, BUILT_IN))) continue;
            // OpenGL knows blocks by the name of the block, not of the instance
            int struct = elementType(type);
            boolean block = types.get(struct)[0] == TYPE_STRUCT && decorations.containsKey(key(struct, BLOCK));
            variables.add(new Variable(names.getOrDefault(block ? struct : id, ""), type, storage, decoration));
        }
    }

    private static long key(int id, int index) {
        return (long) id << 24 | index;
    }

    private String text(int at) {
        StringBuilder text = new StringBuilder();
        for (int i = 0;; i++) {
            char c = (char) (words[at + (i >> 2)] >> ((i & 3) * 8) & 0xFF);
            if (c == 0) return text.toString();
            text.append(c);
        }
    }

    /**
     * The type inside any arrays.
     */
    int elementType(int type) {
        int[] info = types.get(type);
        while (info[0] == TYPE_ARRAY || info[0] == TYPE_RUNTIME_ARRAY) {
            type = info[2];
            info = types.get(type);
        }
        return type;
    }

    /**
     * Number of array elements, 1 outside arrays.
     */
    int elements(int type) {
        int[] info = types.get(type);
        return info[0] == TYPE_ARRAY ? constants.getOrDefault(info[3], 1) * elements(info[2]) : 1;
    }

    /**
     * {dimension, arrayed, comparison, sampled or storage (1, 2), scalar kind} of a sampler or image.
     */
    int[] image(int type) {
        int[] info = types.get(elementType(type));
        if (info[0] == TYPE_SAMPLED_IMAGE) info = types.get(info[2]);
        return new int[]{info[3], info[5], info[4], info[7], kind(info[2])};
    }

    /**
     * Scalar kind an attribute is read as.
     */
    int kind(int type) {
        int[] info = types.get(elementType(type));
        return switch (info[0]) {
            case TYPE_VECTOR, TYPE_MATRIX -> kind(info[2]);
            case TYPE_INT -> info[3] == 0 ? UINT : INT;
            default -> FLOAT;
        };
    }

    /**
     * Locations an input or output takes up.
     */
    int locations(int type) {
        int[] info = types.get(type);
        return switch (info[0]) {
            case TYPE_ARRAY -> constants.getOrDefault(info[3], 1) * locations(info[2]);
            case TYPE_MATRIX -> info[3];
            case TYPE_STRUCT -> {
                int sum = 0;
                for (int i = 2; i < info.length; i++) sum += locations(info[i]);
                yield sum;
            }
            default -> 1;
        };
    }

    /**
     * Visits every plain value of a block. Members of a named block get the block's name as a prefix, as in OpenGL.
     */
    void leaves(Variable block, Consumer<Leaf> out) {
        members(elementType(block.type), "", 0, out);
    }

    private void members(int struct, String prefix, int offset, Consumer<Leaf> out) {
        int[] info = types.get(struct);
        for (int i = 0; i < info.length - 2; i++) {
            Integer matrixStride = memberValue(struct, i, MATRIX_STRIDE), start = memberValue(struct, i, OFFSET);
            member(info[i + 2], prefix + memberNames.getOrDefault(key(struct, i), ""), offset + (start == null ? 0 : start), matrixStride == null ? 0 : matrixStride, out);
        }
    }

    private void member(int type, String name, int offset, int matrixStride, Consumer<Leaf> out) {
        int[] info = types.get(type);
        switch (info[0]) {
            case TYPE_STRUCT -> members(type, name + ".", offset, out);
            case TYPE_RUNTIME_ARRAY -> {
            }
            case TYPE_ARRAY -> {
                int count = constants.getOrDefault(info[3], 1), stride = words[decorations.get(key(type, ARRAY_STRIDE))];
                int element = types.get(info[2])[0];
                if (element != TYPE_STRUCT && element != TYPE_ARRAY) {
                    out.accept(new Leaf(name + "[0]", glType(info[2]), count, offset, stride, matrixStride));
                    return;
                }
                for (int i = 0; i < count; i++) member(info[2], name + "[" + i + "]", offset + i * stride, matrixStride, out);
            }
            default -> out.accept(new Leaf(name, glType(type), 1, offset, 0, matrixStride));
        }
    }

    private @Nullable Integer memberValue(int struct, int member, int decoration) {
        Integer at = memberDecorations.get(key(struct, member) << 8 | decoration);
        return at == null ? null : words[at];
    }

    /**
     * Bytes of a block up to the end of its last fixed-size member.
     */
    int blockSize(Variable block) {
        int[] size = {0};
        leaves(block, leaf -> {
            int[] shape = shape(leaf.glType);
            int value = shape[2] > 1 ? shape[2] * leaf.matrixStride : shape[1] * 4;
            size[0] = Math.max(size[0], leaf.offset + (leaf.arrayStride == 0 ? value : leaf.arrayStride * leaf.size));
        });
        return size[0] + 15 & -16;
    }

    int glType(int type) {
        int[] info = types.get(type);
        return switch (info[0]) {
            case TYPE_INT -> info[3] == 0 ? 0x1405 : 0x1404;
            case TYPE_VECTOR -> switch (kind(type)) {
                case INT -> 0x8B53 + info[3] - 2;
                case UINT -> 0x8DC6 + info[3] - 2;
                default -> 0x8B50 + info[3] - 2;
            };
            case TYPE_MATRIX -> {
                int columns = info[3], rows = types.get(info[2])[3];
                yield columns == rows ? 0x8B5A + columns - 2 : 0x8B65 + (columns - 2) * 2 + (rows > columns ? rows - 3 : rows - 2);
            }
            case TYPE_SAMPLED_IMAGE, TYPE_IMAGE -> samplerType(image(type));
            default -> 0x1406;
        };
    }

    private static int samplerType(int[] image) {
        boolean arrayed = image[1] != 0;
        int shape = switch (image[0]) {
            case DIM_1D -> arrayed ? 5 : 0;
            case DIM_3D -> 2;
            case DIM_CUBE -> 3;
            case DIM_RECT -> 4;
            case DIM_BUFFER -> 7;
            default -> arrayed ? 6 : 1;
        };
        // GL_IMAGE_1D and on are ordered differently, and only programs that list their own uniforms see them
        if (image[3] == 2) return 0x904D;
        if (image[4] != FLOAT) return (image[4] == INT ? 0x8DC9 : 0x8DD1) + shape;
        if (image[2] == 1) return new int[]{0x8B61, 0x8B62, 0x8B5F, 0x8DC5, 0x8B64, 0x8DC3, 0x8DC4, 0x8DC2}[shape];
        return new int[]{0x8B5D, 0x8B5E, 0x8B5F, 0x8B60, 0x8B63, 0x8DC0, 0x8DC1, 0x8DC2}[shape];
    }

    /**
     * {scalar kind, rows, columns} of a value; samplers count as one int.
     */
    static int[] shape(int glType) {
        return switch (glType) {
            case 0x1406 -> new int[]{FLOAT, 1, 1};
            case 0x8B50, 0x8B51, 0x8B52 -> new int[]{FLOAT, glType - 0x8B50 + 2, 1};
            case 0x8B53, 0x8B54, 0x8B55 -> new int[]{INT, glType - 0x8B53 + 2, 1};
            case 0x1405 -> new int[]{UINT, 1, 1};
            case 0x8DC6, 0x8DC7, 0x8DC8 -> new int[]{UINT, glType - 0x8DC6 + 2, 1};
            case 0x8B5A, 0x8B5B, 0x8B5C -> new int[]{FLOAT, glType - 0x8B5A + 2, glType - 0x8B5A + 2};
            case 0x8B65 -> new int[]{FLOAT, 3, 2};
            case 0x8B66 -> new int[]{FLOAT, 4, 2};
            case 0x8B67 -> new int[]{FLOAT, 2, 3};
            case 0x8B68 -> new int[]{FLOAT, 4, 3};
            case 0x8B69 -> new int[]{FLOAT, 2, 4};
            case 0x8B6A -> new int[]{FLOAT, 3, 4};
            default -> new int[]{INT, 1, 1};
        };
    }
}
