package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memGetAddress;
import static org.lwjgl.system.MemoryUtil.memGetFloat;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memPutAddress;
import static org.lwjgl.system.MemoryUtil.memPutFloat;
import static org.lwjgl.system.MemoryUtil.memPutInt;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL43C;

/**
 * Vertex array objects and constant attributes.
 */
public final class GlArrays {
    private static @Nullable GlVertexArray[] table = new GlVertexArray[64];
    private static final ArrayDeque<Integer> FREE_NAMES = new ArrayDeque<>();
    private static int nextName = 1;

    private GlArrays() {
    }

    private static @Nullable GlVertexArray get(int name) {
        return name > 0 && name < table.length ? table[name] : null;
    }

    public static void nglGenVertexArrays(int count, long names) {
        for (int i = 0; i < count; i++) {
            Integer reused = FREE_NAMES.poll();
            int name = reused != null ? reused : nextName++;
            if (name >= table.length) table = Arrays.copyOf(table, table.length * 2);
            table[name] = new GlVertexArray(name);
            memPutInt(names + i * 4L, name);
        }
    }

    public static void nglCreateVertexArrays(int count, long names) {
        nglGenVertexArrays(count, names);
    }

    public static void nglDeleteVertexArrays(int count, long names) {
        for (int i = 0; i < count; i++) {
            int name = memGetInt(names + i * 4L);
            GlVertexArray array = get(name);
            if (array == null) continue;
            if (GlState.vertexArray == array) glBindVertexArray(0);
            for (int binding = 0; binding < GlVertexArray.ATTRIBUTES; binding++) array.bind(binding, null);
            array.bindElements(null);
            table[name] = null;
            FREE_NAMES.add(name);
        }
    }

    public static boolean glIsVertexArray(int name) {
        return get(name) != null;
    }

    public static void glBindVertexArray(int name) {
        GlVertexArray array = name == 0 ? GlState.defaultVertexArray : get(name);
        if (array == GlState.vertexArray) return;
        if (array == null) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        GlState.vertexArray = array;
        GlState.dirty |= Dirty.VERTEX;
    }

    /**
     * Changes a vertex array by name.
     */
    private static void on(int name, Consumer<GlVertexArray> action) {
        GlVertexArray array = get(name);
        if (array == null) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        action.accept(array);
        if (array == GlState.vertexArray) GlState.dirty |= Dirty.VERTEX;
    }

    private static boolean valid(int index) {
        if (index >= 0 && index < GlVertexArray.ATTRIBUTES) return true;
        GlState.fail(GL11C.GL_INVALID_VALUE);
        return false;
    }

    static int elementSize(int size, int type) {
        int components = size == GL12C.GL_BGRA ? 4 : size;
        return switch (type) {
            case GL11C.GL_BYTE, GL11C.GL_UNSIGNED_BYTE -> components;
            case GL11C.GL_SHORT, GL11C.GL_UNSIGNED_SHORT, GL30C.GL_HALF_FLOAT -> components * 2;
            case GL11C.GL_DOUBLE -> components * 8;
            case GL12C.GL_UNSIGNED_INT_2_10_10_10_REV, GL33C.GL_INT_2_10_10_10_REV -> 4;
            default -> components * 4;
        };
    }

    private static void format(GlVertexArray array, int index, int size, int type, boolean normalized, boolean integer, int offset) {
        array.size[index] = size;
        array.type[index] = type;
        array.normalized[index] = normalized;
        array.integer[index] = integer;
        array.relativeOffset[index] = offset;
    }

    private static void pointer(int index, int size, int type, boolean normalized, boolean integer, int stride, long pointer) {
        if (!valid(index)) return;
        GlVertexArray array = GlState.vertexArray;
        // the core profile has no arrays in client memory
        if (GlState.arrayBuffer == null && pointer != 0) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        format(array, index, size, type, normalized, integer, 0);
        array.binding[index] = index;
        array.bind(index, GlState.arrayBuffer);
        array.offset[index] = pointer;
        array.givenStride[index] = stride;
        array.stride[index] = stride != 0 ? stride : elementSize(size, type);
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void nglVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long pointer) {
        pointer(index, size, type, normalized, false, stride, pointer);
    }

    public static void nglVertexAttribIPointer(int index, int size, int type, int stride, long pointer) {
        pointer(index, size, type, false, true, stride, pointer);
    }

    private static void enable(GlVertexArray array, int index, boolean on) {
        if (valid(index)) array.enabled = on ? array.enabled | 1 << index : array.enabled & ~(1 << index);
    }

    public static void glEnableVertexAttribArray(int index) {
        enable(GlState.vertexArray, index, true);
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glDisableVertexAttribArray(int index) {
        enable(GlState.vertexArray, index, false);
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glEnableVertexArrayAttrib(int name, int index) {
        on(name, array -> enable(array, index, true));
    }

    public static void glDisableVertexArrayAttrib(int name, int index) {
        on(name, array -> enable(array, index, false));
    }

    public static void glVertexAttribDivisor(int index, int divisor) {
        if (!valid(index)) return;
        GlState.vertexArray.binding[index] = index;
        GlState.vertexArray.divisor[index] = divisor;
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glVertexAttribFormat(int index, int size, int type, boolean normalized, int offset) {
        if (!valid(index)) return;
        format(GlState.vertexArray, index, size, type, normalized, false, offset);
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glVertexAttribIFormat(int index, int size, int type, int offset) {
        if (!valid(index)) return;
        format(GlState.vertexArray, index, size, type, false, true, offset);
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glVertexArrayAttribFormat(int name, int index, int size, int type, boolean normalized, int offset) {
        if (valid(index)) on(name, array -> format(array, index, size, type, normalized, false, offset));
    }

    public static void glVertexArrayAttribIFormat(int name, int index, int size, int type, int offset) {
        if (valid(index)) on(name, array -> format(array, index, size, type, false, true, offset));
    }

    public static void glVertexAttribBinding(int index, int binding) {
        if (!valid(index) || !valid(binding)) return;
        GlState.vertexArray.binding[index] = binding;
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glVertexArrayAttribBinding(int name, int index, int binding) {
        if (valid(index) && valid(binding)) on(name, array -> array.binding[index] = binding);
    }

    public static void glVertexBindingDivisor(int binding, int divisor) {
        if (!valid(binding)) return;
        GlState.vertexArray.divisor[binding] = divisor;
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glVertexArrayBindingDivisor(int name, int binding, int divisor) {
        if (valid(binding)) on(name, array -> array.divisor[binding] = divisor);
    }

    private static void buffer(GlVertexArray array, int binding, int buffer, long offset, int stride) {
        array.bind(binding, GlBuffers.create(buffer));
        array.offset[binding] = offset;
        array.stride[binding] = array.givenStride[binding] = stride;
    }

    public static void glBindVertexBuffer(int binding, int buffer, long offset, int stride) {
        if (!valid(binding)) return;
        buffer(GlState.vertexArray, binding, buffer, offset, stride);
        GlState.dirty |= Dirty.VERTEX;
    }

    public static void glVertexArrayVertexBuffer(int name, int binding, int buffer, long offset, int stride) {
        if (valid(binding)) on(name, array -> buffer(array, binding, buffer, offset, stride));
    }

    public static void nglBindVertexBuffers(int first, int count, long buffers, long offsets, long strides) {
        for (int i = 0; i < count; i++) {
            if (buffers == 0) glBindVertexBuffer(first + i, 0, 0, 16);
            else glBindVertexBuffer(first + i, memGetInt(buffers + i * 4L), memGetAddress(offsets + i * 8L), memGetInt(strides + i * 4L));
        }
    }

    public static void glVertexArrayElementBuffer(int name, int buffer) {
        on(name, array -> array.bindElements(GlBuffers.create(buffer)));
    }

    private static int parameter(int index, int name) {
        GlVertexArray array = GlState.vertexArray;
        int binding = array.binding[index];
        GlBuffer buffer = array.buffer[binding];
        return switch (name) {
            case GL20C.GL_VERTEX_ATTRIB_ARRAY_ENABLED -> array.enabled >> index & 1;
            case GL20C.GL_VERTEX_ATTRIB_ARRAY_SIZE -> array.size[index];
            case GL20C.GL_VERTEX_ATTRIB_ARRAY_STRIDE -> array.givenStride[binding];
            case GL20C.GL_VERTEX_ATTRIB_ARRAY_TYPE -> array.type[index];
            case GL20C.GL_VERTEX_ATTRIB_ARRAY_NORMALIZED -> array.normalized[index] ? 1 : 0;
            case GL15C.GL_VERTEX_ATTRIB_ARRAY_BUFFER_BINDING -> buffer == null ? 0 : buffer.name;
            case GL30C.GL_VERTEX_ATTRIB_ARRAY_INTEGER -> array.integer[index] ? 1 : 0;
            case GL33C.GL_VERTEX_ATTRIB_ARRAY_DIVISOR -> array.divisor[binding];
            case GL43C.GL_VERTEX_ATTRIB_BINDING -> binding;
            case GL43C.GL_VERTEX_ATTRIB_RELATIVE_OFFSET -> array.relativeOffset[index];
            default -> 0;
        };
    }

    public static void nglGetVertexAttribiv(int index, int name, long out) {
        if (!valid(index)) return;
        if (name != GL20C.GL_CURRENT_VERTEX_ATTRIB) memPutInt(out, parameter(index, name));
        else for (int i = 0; i < 4; i++) memPutInt(out + i * 4L, Math.round(Float.intBitsToFloat(GlState.constantAttributes[index * 4 + i])));
    }

    public static void nglGetVertexAttribfv(int index, int name, long out) {
        if (!valid(index)) return;
        if (name != GL20C.GL_CURRENT_VERTEX_ATTRIB) memPutFloat(out, parameter(index, name));
        else for (int i = 0; i < 4; i++) memPutInt(out + i * 4L, GlState.constantAttributes[index * 4 + i]);
    }

    public static void nglGetVertexAttribPointerv(int index, int name, long out) {
        if (valid(index)) memPutAddress(out, GlState.vertexArray.offset[GlState.vertexArray.binding[index]]);
    }

    /**
     * Sets what a shader reads from a disabled array, as raw bits.
     */
    private static void constant(int index, int x, int y, int z, int w) {
        if (!valid(index)) return;
        int[] all = GlState.constantAttributes;
        all[index * 4] = x;
        all[index * 4 + 1] = y;
        all[index * 4 + 2] = z;
        all[index * 4 + 3] = w;
        GlState.dirty |= Dirty.VERTEX;
    }

    private static void constant(int index, float x, float y, float z, float w) {
        constant(index, Float.floatToRawIntBits(x), Float.floatToRawIntBits(y), Float.floatToRawIntBits(z), Float.floatToRawIntBits(w));
    }

    public static void glVertexAttrib1f(int index, float x) {
        constant(index, x, 0f, 0f, 1f);
    }

    public static void glVertexAttrib2f(int index, float x, float y) {
        constant(index, x, y, 0f, 1f);
    }

    public static void glVertexAttrib3f(int index, float x, float y, float z) {
        constant(index, x, y, z, 1f);
    }

    public static void glVertexAttrib4f(int index, float x, float y, float z, float w) {
        constant(index, x, y, z, w);
    }

    public static void glVertexAttrib2s(int index, short x, short y) {
        constant(index, x, y, 0f, 1f);
    }

    public static void glVertexAttrib4Nub(int index, byte x, byte y, byte z, byte w) {
        constant(index, (x & 0xFF) / 255f, (y & 0xFF) / 255f, (z & 0xFF) / 255f, (w & 0xFF) / 255f);
    }

    public static void nglVertexAttrib2fv(int index, long v) {
        constant(index, memGetFloat(v), memGetFloat(v + 4), 0f, 1f);
    }

    public static void nglVertexAttrib3fv(int index, long v) {
        constant(index, memGetFloat(v), memGetFloat(v + 4), memGetFloat(v + 8), 1f);
    }

    public static void nglVertexAttrib4fv(int index, long v) {
        constant(index, memGetFloat(v), memGetFloat(v + 4), memGetFloat(v + 8), memGetFloat(v + 12));
    }

    public static void glVertexAttribI1i(int index, int x) {
        constant(index, x, 0, 0, 1);
    }

    public static void glVertexAttribI2i(int index, int x, int y) {
        constant(index, x, y, 0, 1);
    }

    public static void glVertexAttribI3i(int index, int x, int y, int z) {
        constant(index, x, y, z, 1);
    }

    public static void glVertexAttribI4i(int index, int x, int y, int z, int w) {
        constant(index, x, y, z, w);
    }

    public static void glVertexAttribI1ui(int index, int x) {
        constant(index, x, 0, 0, 1);
    }

    public static void glVertexAttribI2ui(int index, int x, int y) {
        constant(index, x, y, 0, 1);
    }

    public static void glVertexAttribI3ui(int index, int x, int y, int z) {
        constant(index, x, y, z, 1);
    }

    public static void glVertexAttribI4ui(int index, int x, int y, int z, int w) {
        constant(index, x, y, z, w);
    }
}
