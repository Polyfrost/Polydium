package org.polyfrost.polydium.client;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SpirvUnwrittenInputs {
    private static final int MAGIC = 0x07230203;
    private static final int VERSION_1_4 = 0x00010400;

    private static final int OP_NAME = 5;
    private static final int OP_EXT_INST_IMPORT = 11;
    private static final int OP_EXT_INST = 12;
    private static final int OP_ENTRY_POINT = 15;
    private static final int OP_TYPE_BOOL = 20;
    private static final int OP_TYPE_INT = 21;
    private static final int OP_TYPE_FLOAT = 22;
    private static final int OP_TYPE_VECTOR = 23;
    private static final int OP_TYPE_MATRIX = 24;
    private static final int OP_TYPE_ARRAY = 28;
    private static final int OP_TYPE_POINTER = 32;
    private static final int OP_CONSTANT = 43;
    private static final int OP_CONSTANT_NULL = 46;
    private static final int OP_FUNCTION = 54;
    private static final int OP_FUNCTION_CALL = 57;
    private static final int OP_VARIABLE = 59;
    private static final int OP_COPY_MEMORY = 63;
    private static final int OP_COPY_MEMORY_SIZED = 64;
    private static final int OP_ACCESS_CHAIN = 65;
    private static final int OP_IN_BOUNDS_ACCESS_CHAIN = 66;
    private static final int OP_PTR_ACCESS_CHAIN = 67;
    private static final int OP_IN_BOUNDS_PTR_ACCESS_CHAIN = 70;
    private static final int OP_DECORATE = 71;
    private static final int OP_COPY_OBJECT = 83;
    private static final int OP_DECORATE_ID = 332;
    private static final int OP_DECORATE_STRING = 5632;

    private static final int STORAGE_INPUT = 1;
    private static final int STORAGE_PRIVATE = 6;
    private static final int DECORATION_LOCATION = 30;
    private static final int GLSL_INTERPOLATE_AT_CENTROID = 76;
    private static final int GLSL_INTERPOLATE_AT_OFFSET = 78;

    private SpirvUnwrittenInputs() {
    }

    @FunctionalInterface
    public interface Filter {
        boolean isUnwritten(@Nullable String name, int location, int slots);
    }

    public static @Nullable Result zeroFill(ByteBuffer spirv, Filter filter) {
        IntBuffer source = spirv.duplicate().order(ByteOrder.nativeOrder()).asIntBuffer();
        int[] words = new int[source.remaining()];
        source.get(words);
        Rewrite rewrite = zeroFill(words, filter);
        if (rewrite == null) {
            return null;
        }
        ByteBuffer out = MemoryUtil.memAlloc(rewrite.words().length * 4);
        out.asIntBuffer().put(rewrite.words());
        return new Result(out, rewrite.names());
    }

    public record Result(ByteBuffer spirv, List<String> names) {
    }

    public record Rewrite(int[] words, List<String> names) {
    }

    public static @Nullable Rewrite zeroFill(int[] words, Filter filter) {
        if (words.length < 5 || words[0] != MAGIC) {
            return null;
        }
        boolean privateInInterface = words[1] >= VERSION_1_4;
        int bound = words[3];

        Map<Integer, String> names = new HashMap<>();
        Map<Integer, Integer> locations = new HashMap<>();
        Map<Integer, int[]> types = new HashMap<>();
        Map<Integer, Integer> constants = new HashMap<>();
        Map<Long, Integer> pointers = new HashMap<>();
        Map<Integer, Integer> nullOfType = new HashMap<>();
        Map<Integer, Integer> inputVariables = new LinkedHashMap<>();
        int glslStd = -1;
        int firstFunction = -1;

        for (int i = 5; i < words.length; ) {
            int count = words[i] >>> 16;
            int op = words[i] & 0xFFFF;
            if (count == 0 || i + count > words.length) {
                return null;
            }
            switch (op) {
                case OP_NAME -> names.put(words[i + 1], readString(words, i + 2));
                case OP_EXT_INST_IMPORT -> {
                    if ("GLSL.std.450".equals(readString(words, i + 2))) glslStd = words[i + 1];
                }
                case OP_DECORATE -> {
                    if (words[i + 2] == DECORATION_LOCATION) locations.put(words[i + 1], words[i + 3]);
                }
                case OP_TYPE_BOOL, OP_TYPE_INT, OP_TYPE_FLOAT, OP_TYPE_VECTOR, OP_TYPE_MATRIX, OP_TYPE_ARRAY ->
                    types.put(words[i + 1], new int[]{op, count > 2 ? words[i + 2] : 0, count > 3 ? words[i + 3] : 0});
                case OP_CONSTANT -> constants.put(words[i + 2], words[i + 3]);
                case OP_CONSTANT_NULL -> nullOfType.putIfAbsent(words[i + 1], words[i + 2]);
                case OP_TYPE_POINTER -> {
                    pointers.put(pointerKey(words[i + 2], words[i + 3]), words[i + 1]);
                    types.put(words[i + 1], new int[]{op, words[i + 2], words[i + 3]});
                }
                case OP_VARIABLE -> {
                    if (words[i + 3] == STORAGE_INPUT) inputVariables.put(words[i + 2], words[i + 1]);
                }
                case OP_FUNCTION -> {
                    if (firstFunction < 0) firstFunction = i;
                }
                default -> {
                }
            }
            i += count;
        }
        if (firstFunction < 0) {
            return null;
        }

        Map<Integer, Integer> demotedPointee = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> variable : inputVariables.entrySet()) {
            Integer location = locations.get(variable.getKey());
            if (location == null) {
                continue;
            }
            int[] pointer = types.get(variable.getValue());
            if (pointer == null || pointer[0] != OP_TYPE_POINTER) {
                return null;
            }
            int slots = slotCount(pointer[2], types, constants);
            if (filter.isUnwritten(names.get(variable.getKey()), location, slots)) {
                if (slots < 0) {
                    return null;
                }
                demotedPointee.put(variable.getKey(), pointer[2]);
            }
        }
        if (demotedPointee.isEmpty()) {
            return null;
        }

        Set<Integer> demotedPointers = new HashSet<>(demotedPointee.keySet());
        Map<Integer, Integer> retyped = new HashMap<>();
        for (int i = firstFunction; i < words.length; i += words[i] >>> 16) {
            int op = words[i] & 0xFFFF;
            switch (op) {
                case OP_ACCESS_CHAIN, OP_IN_BOUNDS_ACCESS_CHAIN, OP_PTR_ACCESS_CHAIN, OP_IN_BOUNDS_PTR_ACCESS_CHAIN, OP_COPY_OBJECT -> {
                    if (demotedPointers.contains(words[i + 3])) {
                        int[] pointer = types.get(words[i + 1]);
                        if (pointer == null || pointer[0] != OP_TYPE_POINTER) {
                            return null;
                        }
                        demotedPointers.add(words[i + 2]);
                        retyped.put(words[i + 2], pointer[2]);
                    }
                }
                case OP_FUNCTION_CALL, OP_COPY_MEMORY, OP_COPY_MEMORY_SIZED -> {
                    for (int w = i + 1; w < i + (words[i] >>> 16); w++) {
                        if (demotedPointers.contains(words[w])) return null;
                    }
                }
                case OP_EXT_INST -> {
                    int instruction = words[i + 4];
                    if (words[i + 3] == glslStd && instruction >= GLSL_INTERPOLATE_AT_CENTROID && instruction <= GLSL_INTERPOLATE_AT_OFFSET
                        && demotedPointers.contains(words[i + 5])) {
                        return null;
                    }
                }
                default -> {
                }
            }
        }

        IntArrayList added = new IntArrayList();
        Map<Integer, Integer> privatePointers = new HashMap<>();
        Set<Integer> pointees = new HashSet<>(demotedPointee.values());
        pointees.addAll(retyped.values());
        for (int pointee : pointees) {
            Integer existing = pointers.get(pointerKey(STORAGE_PRIVATE, pointee));
            if (existing == null) {
                existing = bound++;
                added.add((4 << 16) | OP_TYPE_POINTER);
                added.add(existing.intValue());
                added.add(STORAGE_PRIVATE);
                added.add(pointee);
            }
            privatePointers.put(pointee, existing);
        }
        for (int pointee : new HashSet<>(demotedPointee.values())) {
            if (!nullOfType.containsKey(pointee)) {
                int id = bound++;
                added.add((3 << 16) | OP_CONSTANT_NULL);
                added.add(pointee);
                added.add(id);
                nullOfType.put(pointee, id);
            }
        }
        for (Map.Entry<Integer, Integer> variable : demotedPointee.entrySet()) {
            added.add((5 << 16) | OP_VARIABLE);
            added.add(privatePointers.get(variable.getValue()).intValue());
            added.add(variable.getKey().intValue());
            added.add(STORAGE_PRIVATE);
            added.add(nullOfType.get(variable.getValue()).intValue());
        }

        IntArrayList out = new IntArrayList(words.length + added.size());
        for (int w = 0; w < 5; w++) out.add(words[w]);
        out.set(3, bound);
        for (int i = 5; i < words.length; ) {
            int count = words[i] >>> 16;
            int op = words[i] & 0xFFFF;
            if (i == firstFunction) {
                out.addAll(added);
            }
            switch (op) {
                case OP_ENTRY_POINT -> {
                    if (privateInInterface) {
                        out.addElements(out.size(), words, i, count);
                    } else {
                        int nameEnd = i + 3 + stringWords(words, i + 3);
                        int start = out.size();
                        out.addElements(out.size(), words, i, nameEnd - i);
                        for (int w = nameEnd; w < i + count; w++) {
                            if (!demotedPointee.containsKey(words[w])) out.add(words[w]);
                        }
                        out.set(start, ((out.size() - start) << 16) | OP_ENTRY_POINT);
                    }
                }
                case OP_DECORATE, OP_DECORATE_ID, OP_DECORATE_STRING -> {
                    if (!demotedPointee.containsKey(words[i + 1])) out.addElements(out.size(), words, i, count);
                }
                case OP_VARIABLE -> {
                    if (!demotedPointee.containsKey(words[i + 2])) out.addElements(out.size(), words, i, count);
                }
                case OP_ACCESS_CHAIN, OP_IN_BOUNDS_ACCESS_CHAIN, OP_PTR_ACCESS_CHAIN, OP_IN_BOUNDS_PTR_ACCESS_CHAIN, OP_COPY_OBJECT -> {
                    int start = out.size();
                    out.addElements(out.size(), words, i, count);
                    Integer pointee = retyped.get(words[i + 2]);
                    if (pointee != null) out.set(start + 1, privatePointers.get(pointee).intValue());
                }
                default -> out.addElements(out.size(), words, i, count);
            }
            i += count;
        }

        List<String> demotedNames = new ArrayList<>();
        for (int id : demotedPointee.keySet()) {
            demotedNames.add(names.getOrDefault(id, "%" + id));
        }
        return new Rewrite(out.toIntArray(), demotedNames);
    }

    private static int slotCount(int type, Map<Integer, int[]> types, Map<Integer, Integer> constants) {
        int[] info = types.get(type);
        if (info == null) {
            return -1;
        }
        return switch (info[0]) {
            case OP_TYPE_BOOL, OP_TYPE_INT, OP_TYPE_FLOAT, OP_TYPE_VECTOR, OP_TYPE_MATRIX -> 1;
            case OP_TYPE_ARRAY -> {
                Integer length = constants.get(info[2]);
                int element = slotCount(info[1], types, constants);
                yield length == null || element < 0 ? -1 : length * element;
            }
            default -> -1;
        };
    }

    private static long pointerKey(int storageClass, int pointee) {
        return ((long) storageClass << 32) | (pointee & 0xFFFFFFFFL);
    }

    private static int stringWords(int[] words, int start) {
        int w = start;
        while (w < words.length && (words[w] >>> 24) != 0) w++;
        return w - start + 1;
    }

    private static String readString(int[] words, int start) {
        StringBuilder builder = new StringBuilder();
        for (int w = start; w < words.length; w++) {
            for (int b = 0; b < 4; b++) {
                int c = (words[w] >>> (b * 8)) & 0xFF;
                if (c == 0) return builder.toString();
                builder.append((char) c);
            }
        }
        return builder.toString();
    }
}
