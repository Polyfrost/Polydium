package org.polyfrost.polydium.gl;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Pointer;
import org.lwjgl.vulkan.VK12;
import org.polyfrost.polydium.gl.GlProgram.Resource;
import org.polyfrost.polydium.gl.GlProgram.Uniform;

/**
 * Shader and program objects and their uniforms. Shaders and programs share one name space, as in GL.
 */
public final class GlPrograms {
    private static final class Shader {
        final int name, type;
        String source = "";
        String log = "";
        @Nullable
        Glsl compiled;
        boolean deleted;
        int attachments;

        Shader(int name, int type) {
            this.name = name;
            this.type = type;
        }
    }

    private static final class Program {
        final int name;
        final List<Shader> attached = new ArrayList<>();
        final Map<String, Integer> attributeBindings = new HashMap<>(), outputBindings = new HashMap<>();
        String log = "";
        boolean deleted, validated;
        /**
         * Null until a link succeeds.
         */
        @Nullable
        GlProgram linked;

        Program(int name) {
            this.name = name;
        }
    }

    private static Object[] objects = new Object[64];
    private static int nextName = 1;
    private static final GlProgram EMPTY = new GlProgram(0);
    /**
     * Program object behind GlState.program.
     */
    private static @Nullable Program current;

    private GlPrograms() {
    }

    private static @Nullable Object object(int name) {
        return name > 0 && name < objects.length ? objects[name] : null;
    }

    private static @Nullable Program program(int name) {
        if (object(name) instanceof Program program) return program;
        GlState.fail(object(name) == null ? GL11C.GL_INVALID_VALUE : GL11C.GL_INVALID_OPERATION);
        return null;
    }

    private static @Nullable GlProgram linked(int name) {
        Program program = program(name);
        if (program == null) return null;
        if (program.linked == null) GlState.fail(GL11C.GL_INVALID_OPERATION);
        return program.linked;
    }

    private static @Nullable Shader shader(int name) {
        if (object(name) instanceof Shader shader) return shader;
        GlState.fail(object(name) == null ? GL11C.GL_INVALID_VALUE : GL11C.GL_INVALID_OPERATION);
        return null;
    }

    private static int newName() {
        if (nextName == objects.length) objects = Arrays.copyOf(objects, nextName * 2);
        return nextName++;
    }

    private static void putInt(long address, int value) {
        if (address != 0) MemoryUtil.memPutInt(address, value);
    }

    /**
     * glGet*Log, glGet*Name and glGetShaderSource all return text the same way.
     */
    private static void putText(String text, int capacity, long length, long address) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        int count = Math.max(0, Math.min(bytes.length, capacity - 1));
        if (address != 0 && capacity > 0) {
            for (int i = 0; i < count; i++) MemoryUtil.memPutByte(address + i, bytes[i]);
            MemoryUtil.memPutByte(address + count, (byte) 0);
        }
        putInt(length, count);
    }

    private static int textLength(String text) {
        return text.isEmpty() ? 0 : text.getBytes(StandardCharsets.UTF_8).length + 1;
    }

    public static int glCreateShader(int type) {
        if (type != GL20C.GL_VERTEX_SHADER && type != GL20C.GL_FRAGMENT_SHADER && type != GL32C.GL_GEOMETRY_SHADER && type != GL43C.GL_COMPUTE_SHADER
                && type != 0x8E88 && type != 0x8E87) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return 0;
        }
        int name = newName();
        objects[name] = new Shader(name, type);
        return name;
    }

    public static int glCreateProgram() {
        int name = newName();
        objects[name] = new Program(name);
        return name;
    }

    public static int glCreateShaderObjectARB(int type) {
        return glCreateShader(type);
    }

    public static int glCreateProgramObjectARB() {
        return glCreateProgram();
    }

    public static void glAttachObjectARB(int program, int shader) {
        glAttachShader(program, shader);
    }

    public static void glDetachObjectARB(int program, int shader) {
        glDetachShader(program, shader);
    }

    public static void glUseProgramObjectARB(int program) {
        glUseProgram(program);
    }

    public static void glDeleteObjectARB(int name) {
        if (glIsProgram(name)) glDeleteProgram(name);
        else glDeleteShader(name);
    }

    public static void nglGetObjectParameterivARB(int name, int parameter, long out) {
        if (glIsProgram(name)) nglGetProgramiv(name, parameter, out);
        else nglGetShaderiv(name, parameter, out);
    }

    public static void nglGetInfoLogARB(int name, int capacity, long length, long out) {
        if (glIsProgram(name)) nglGetProgramInfoLog(name, capacity, length, out);
        else nglGetShaderInfoLog(name, capacity, length, out);
    }

    public static boolean glIsShader(int name) {
        return object(name) instanceof Shader;
    }

    public static boolean glIsProgram(int name) {
        return object(name) instanceof Program;
    }

    public static void glDeleteShader(int name) {
        if (name == 0) return;
        Shader shader = shader(name);
        if (shader == null) return;
        shader.deleted = true;
        if (shader.attachments == 0) objects[name] = null;
    }

    public static void glDeleteProgram(int name) {
        if (name == 0) return;
        Program program = program(name);
        if (program == null) return;
        program.deleted = true;
        if (program != current) free(program);
    }

    private static void free(Program program) {
        for (Shader shader : new ArrayList<>(program.attached)) detach(program, shader);
        if (program.linked != null) ProgramLinker.destroy(program.linked);
        program.linked = null;
        objects[program.name] = null;
    }

    private static void detach(Program program, Shader shader) {
        program.attached.remove(shader);
        if (--shader.attachments == 0 && shader.deleted) objects[shader.name] = null;
    }

    public static void glAttachShader(int programName, int shaderName) {
        Program program = program(programName);
        Shader shader = shader(shaderName);
        if (program == null || shader == null) return;
        if (program.attached.contains(shader)) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        program.attached.add(shader);
        shader.attachments++;
    }

    public static void glDetachShader(int programName, int shaderName) {
        Program program = program(programName);
        Shader shader = shader(shaderName);
        if (program == null || shader == null) return;
        if (program.attached.contains(shader)) detach(program, shader);
        else GlState.fail(GL11C.GL_INVALID_OPERATION);
    }

    public static void nglShaderSource(int name, int count, long strings, long lengths) {
        Shader shader = shader(name);
        if (shader == null) return;
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < count; i++) {
            long text = MemoryUtil.memGetAddress(strings + (long) i * Pointer.POINTER_SIZE);
            int length = lengths == 0 ? -1 : MemoryUtil.memGetInt(lengths + i * 4L);
            source.append(length < 0 ? MemoryUtil.memUTF8(text) : MemoryUtil.memUTF8(text, length));
        }
        shader.source = source.toString();
    }

    public static void glCompileShader(int name) {
        Shader shader = shader(name);
        if (shader == null) return;
        shader.compiled = null;
        shader.log = "";
        if (shader.type == 0x8E88 || shader.type == 0x8E87 || (shader.type == GL32C.GL_GEOMETRY_SHADER && !Vk.geometryShader)) {
            shader.log = "ERROR: this shader type is not supported\n";
            return;
        }
        try {
            // the compiler always claims to have this extension, and mods have a fallback for GPUs without it
            String source = Vk.shaderInt64 ? shader.source : shader.source.replace("GL_ARB_gpu_shader_int64", "GL_unsupported");
            shader.compiled = new Glsl(shader.type, source);
        } catch (GlslException e) {
            shader.log = String.valueOf(e.getMessage());
            Vk.LOGGER.warn("A shader failed to compile:\n{}", shader.log);
        }
    }

    public static void glLinkProgram(int name) {
        Program program = program(name);
        if (program == null) return;
        GlProgram previous = program.linked;
        program.log = "";
        try {
            List<Glsl> stages = new ArrayList<>();
            for (Shader shader : program.attached) {
                if (shader.compiled == null) throw new GlslException("ERROR: shader " + shader.name + " is not compiled\n");
                stages.add(shader.compiled);
            }
            program.linked = ProgramLinker.link(name, stages, program.attributeBindings, program.outputBindings);
        } catch (GlslException e) {
            program.log = String.valueOf(e.getMessage());
            Vk.LOGGER.warn("A program failed to link:\n{}", program.log);
            program.linked = null;
        }
        // shortcut: a failed relink of the bound program stops its draws instead of keeping the old executable
        if (program == current) {
            GlState.program = program.linked;
            GlState.dirty |= Dirty.PROGRAM;
        }
        if (previous != null) ProgramLinker.destroy(previous);
    }

    public static void glUseProgram(int name) {
        if (current == null ? name == 0 : current.name == name && !current.deleted) return;
        Program program = null;
        if (name != 0) {
            if (linked(name) == null) return;
            program = program(name);
        }
        Program previous = current;
        current = program;
        GlState.program = program == null ? null : program.linked;
        GlState.dirty |= Dirty.PROGRAM;
        if (previous != null && previous.deleted && previous != program) free(previous);
    }

    public static void glValidateProgram(int name) {
        Program program = program(name);
        if (program != null) program.validated = program.linked != null;
    }

    public static void nglGetShaderiv(int name, int parameter, long out) {
        Shader shader = shader(name);
        if (shader == null) return;
        switch (parameter) {
            case 0x8B4F -> putInt(out, shader.type);
            case 0x8B80 -> putInt(out, shader.deleted ? 1 : 0);
            case 0x8B81 -> putInt(out, shader.compiled != null ? 1 : 0);
            case 0x8B84 -> putInt(out, textLength(shader.log));
            case 0x8B88 -> putInt(out, textLength(shader.source));
            default -> GlState.fail(GL11C.GL_INVALID_ENUM);
        }
    }

    private static int longestName(List<String> names) {
        int longest = 0;
        for (String name : names) longest = Math.max(longest, name.length() + 1);
        return longest;
    }

    public static void nglGetProgramiv(int name, int parameter, long out) {
        Program program = program(name);
        if (program == null) return;
        GlProgram info = program.linked == null ? EMPTY : program.linked;
        switch (parameter) {
            case 0x8B80 -> putInt(out, program.deleted ? 1 : 0);
            case 0x8B82 -> putInt(out, program.linked != null ? 1 : 0);
            case 0x8B83 -> putInt(out, program.validated ? 1 : 0);
            case 0x8B84 -> putInt(out, textLength(program.log));
            case 0x8B85 -> putInt(out, program.attached.size());
            case 0x8B86 -> putInt(out, info.uniforms.size());
            case 0x8B87 -> putInt(out, longestName(info.uniforms.stream().map(uniform -> uniform.leaf.name()).toList()));
            case 0x8B89 -> putInt(out, info.attributes.size());
            case 0x8B8A -> putInt(out, longestName(info.attributes.stream().map(GlProgram.Attribute::name).toList()));
            case 0x8A36 -> putInt(out, info.uniformBlocks.size());
            case 0x8A35 -> putInt(out, longestName(info.uniformBlocks.stream().map(block -> block.name).toList()));
            // Binary length, retrievable hint, separable, transform feedback varyings, atomic counters.
            case 0x8741, 0x8257, 0x8258, 0x8C83, 0x8C76, 0x92D9 -> putInt(out, 0);
            case 0x8C7F -> putInt(out, 0x8C8C);
            case GL43C.GL_COMPUTE_WORK_GROUP_SIZE -> {
                for (int i = 0; i < 3; i++) putInt(out + i * 4L, info.localSize[i]);
            }
            default -> GlState.fail(GL11C.GL_INVALID_ENUM);
        }
    }

    public static void nglGetShaderInfoLog(int name, int capacity, long length, long out) {
        Shader shader = shader(name);
        if (shader != null) putText(shader.log, capacity, length, out);
    }

    public static void nglGetProgramInfoLog(int name, int capacity, long length, long out) {
        Program program = program(name);
        if (program != null) putText(program.log, capacity, length, out);
    }

    public static void nglGetShaderSource(int name, int capacity, long length, long out) {
        Shader shader = shader(name);
        if (shader != null) putText(shader.source, capacity, length, out);
    }

    public static void nglGetAttachedShaders(int name, int capacity, long count, long out) {
        Program program = program(name);
        if (program == null) return;
        int written = Math.min(capacity, program.attached.size());
        for (int i = 0; i < written; i++) putInt(out + i * 4L, program.attached.get(i).name);
        putInt(count, written);
    }

    public static int nglGetUniformLocation(int name, long uniform) {
        GlProgram program = linked(name);
        return program == null ? -1 : program.locations.getOrDefault(MemoryUtil.memUTF8(uniform), -1);
    }

    public static int nglGetAttribLocation(int name, long attribute) {
        GlProgram program = linked(name);
        if (program == null) return -1;
        String wanted = MemoryUtil.memUTF8(attribute);
        for (GlProgram.Attribute candidate : program.attributes) if (candidate.name().equals(wanted)) return candidate.location();
        return -1;
    }

    public static void nglBindAttribLocation(int name, int index, long attribute) {
        Program program = program(name);
        if (index < 0 || index >= 16) GlState.fail(GL11C.GL_INVALID_VALUE);
        else if (program != null) program.attributeBindings.put(MemoryUtil.memUTF8(attribute), index);
    }

    public static void nglBindFragDataLocation(int name, int color, long output) {
        Program program = program(name);
        if (color < 0 || color >= GlFramebuffer.MAX_COLOR) GlState.fail(GL11C.GL_INVALID_VALUE);
        else if (program != null) program.outputBindings.put(MemoryUtil.memUTF8(output), color);
    }

    public static int nglGetFragDataLocation(int name, long output) {
        GlProgram program = linked(name);
        return program == null ? -1 : program.outputs.getOrDefault(MemoryUtil.memUTF8(output), -1);
    }

    private static @Nullable Uniform activeUniform(int name, int index) {
        GlProgram program = linked(name);
        if (program == null) return null;
        if (index >= 0 && index < program.uniforms.size()) return program.uniforms.get(index);
        GlState.fail(GL11C.GL_INVALID_VALUE);
        return null;
    }

    public static void nglGetActiveUniform(int name, int index, int capacity, long length, long size, long type, long out) {
        Uniform uniform = activeUniform(name, index);
        if (uniform == null) return;
        putInt(size, uniform.leaf.size());
        putInt(type, uniform.leaf.glType());
        putText(uniform.leaf.name(), capacity, length, out);
    }

    public static void nglGetActiveUniformName(int name, int index, int capacity, long length, long out) {
        Uniform uniform = activeUniform(name, index);
        if (uniform != null) putText(uniform.leaf.name(), capacity, length, out);
    }

    public static void nglGetActiveAttrib(int name, int index, int capacity, long length, long size, long type, long out) {
        GlProgram program = linked(name);
        if (program == null) return;
        if (index < 0 || index >= program.attributes.size()) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlProgram.Attribute attribute = program.attributes.get(index);
        putInt(size, attribute.size());
        putInt(type, attribute.glType());
        putText(attribute.name(), capacity, length, out);
    }

    public static void nglGetUniformIndices(int name, int count, long names, long out) {
        GlProgram program = linked(name);
        if (program == null) return;
        for (int i = 0; i < count; i++) {
            String wanted = MemoryUtil.memUTF8(MemoryUtil.memGetAddress(names + (long) i * Pointer.POINTER_SIZE));
            int found = -1;
            for (int j = 0; j < program.uniforms.size(); j++) {
                String candidate = program.uniforms.get(j).leaf.name();
                if (candidate.equals(wanted) || candidate.equals(wanted + "[0]")) found = j;
            }
            putInt(out + i * 4L, found);
        }
    }

    public static void nglGetActiveUniformsiv(int name, int count, long indices, int parameter, long out) {
        for (int i = 0; i < count; i++) {
            Uniform uniform = activeUniform(name, MemoryUtil.memGetInt(indices + i * 4L));
            if (uniform == null) return;
            boolean block = uniform.block >= 0;
            switch (parameter) {
                case 0x8A37 -> putInt(out + i * 4L, uniform.leaf.glType());
                case 0x8A38 -> putInt(out + i * 4L, uniform.leaf.size());
                case 0x8A39 -> putInt(out + i * 4L, uniform.leaf.name().length() + 1);
                case 0x8A3A -> putInt(out + i * 4L, uniform.block);
                case 0x8A3B -> putInt(out + i * 4L, block ? uniform.leaf.offset() : -1);
                case 0x8A3C -> putInt(out + i * 4L, block ? uniform.leaf.arrayStride() : -1);
                case 0x8A3D -> putInt(out + i * 4L, block ? uniform.leaf.matrixStride() : -1);
                case 0x8A3E -> putInt(out + i * 4L, 0);
                default -> GlState.fail(GL11C.GL_INVALID_ENUM);
            }
        }
    }

    public static int nglGetUniformBlockIndex(int name, long block) {
        GlProgram program = linked(name);
        return program == null ? -1 : blockIndex(program.uniformBlocks, MemoryUtil.memUTF8(block));
    }

    private static int blockIndex(List<Resource> blocks, String name) {
        for (int i = 0; i < blocks.size(); i++) if (blocks.get(i).name.equals(name)) return i;
        return -1;
    }

    private static @Nullable GlProgram blockProgram(int name, int index) {
        GlProgram program = linked(name);
        if (program == null || (index >= 0 && index < program.uniformBlocks.size())) return program;
        GlState.fail(GL11C.GL_INVALID_VALUE);
        return null;
    }

    public static void nglGetActiveUniformBlockiv(int name, int index, int parameter, long out) {
        GlProgram program = blockProgram(name, index);
        if (program == null) return;
        Resource block = program.uniformBlocks.get(index);
        List<Uniform> uniforms = program.uniforms;
        switch (parameter) {
            case 0x8A3F -> putInt(out, block.points[0]);
            case 0x8A40 -> putInt(out, block.size);
            case 0x8A41 -> putInt(out, block.name.length() + 1);
            case 0x8A42 -> putInt(out, (int) uniforms.stream().filter(uniform -> uniform.block == index).count());
            case 0x8A43 -> {
                long at = out;
                for (int i = 0; i < uniforms.size(); i++) {
                    if (uniforms.get(i).block != index) continue;
                    putInt(at, i);
                    at += 4;
                }
            }
            case 0x8A44, 0x8A45, 0x8A46 -> putInt(out, 1);
            default -> GlState.fail(GL11C.GL_INVALID_ENUM);
        }
    }

    public static void nglGetActiveUniformBlockName(int name, int index, int capacity, long length, long out) {
        GlProgram program = blockProgram(name, index);
        if (program != null) putText(program.uniformBlocks.get(index).name, capacity, length, out);
    }

    public static void glUniformBlockBinding(int name, int index, int binding) {
        GlProgram program = blockProgram(name, index);
        if (program == null) return;
        if (binding < 0 || binding >= GlState.uniformBuffers.length) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        bindBlock(program, program.uniformBlocks.get(index), binding);
    }

    public static void glShaderStorageBlockBinding(int name, int index, int binding) {
        GlProgram program = linked(name);
        if (program == null) return;
        if (index < 0 || index >= program.storageBlocks.size() || binding < 0 || binding >= GlState.storageBuffers.length) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        bindBlock(program, program.storageBlocks.get(index), binding);
    }

    private static void bindBlock(GlProgram program, Resource block, int binding) {
        if (block.points[0] == binding) return;
        block.points[0] = binding;
        if (program == GlState.program) GlState.dirty |= Dirty.DESCRIPTORS;
    }

    public static int nglGetProgramResourceIndex(int name, int type, long resource) {
        GlProgram program = linked(name);
        if (program == null) return -1;
        String wanted = MemoryUtil.memUTF8(resource);
        return switch (type) {
            case 0x92E6 -> blockIndex(program.storageBlocks, wanted);
            case 0x92E2 -> blockIndex(program.uniformBlocks, wanted);
            default -> -1;
        };
    }

    public static int nglGetProgramResourceLocation(int name, int type, long resource) {
        return switch (type) {
            case 0x92E1 -> nglGetUniformLocation(name, resource);
            case 0x92E3 -> nglGetAttribLocation(name, resource);
            case 0x92E4 -> nglGetFragDataLocation(name, resource);
            default -> -1;
        };
    }

    public static void glProgramParameteri(int name, int parameter, int value) {
        program(name);
    }

    public static void nglGetProgramBinary(int name, int capacity, long length, long format, long out) {
        putInt(length, 0);
        GlState.fail(GL11C.GL_INVALID_OPERATION);
    }

    public static void nglProgramBinary(int name, int format, long binary, int length) {
        GlState.fail(GL11C.GL_INVALID_ENUM);
    }

    public static void nglShaderBinary(int count, long shaders, int format, long binary, int length) {
        GlState.fail(GL11C.GL_INVALID_ENUM);
    }

    public static void glReleaseShaderCompiler() {
    }

    public static void nglGetShaderPrecisionFormat(int shader, int precision, long range, long bits) {
        boolean integer = precision >= 0x8DF3;
        putInt(range, integer ? 31 : 127);
        putInt(range + 4, integer ? 30 : 127);
        putInt(bits, integer ? 0 : 23);
    }

    /**
     * Scratch memory for the calls that take their values as arguments.
     */
    private static final long VALUES = MemoryUtil.nmemAllocChecked(64);

    private static @Nullable GlProgram target() {
        if (GlState.program == null) GlState.fail(GL11C.GL_INVALID_OPERATION);
        return GlState.program;
    }

    /**
     * Writes {@code count} vectors or matrices. {@code kind} is the scalar type of {@code values}.
     */
    private static void set(@Nullable GlProgram program, int location, int count, int rows, int columns, int kind, boolean transpose, long values) {
        if (program == null || location == -1) return;
        Uniform uniform = location < 0 || location >= program.byLocation.length ? null : program.byLocation[location];
        // booleans are unsigned integers in a block, and every kind of value may be written to them
        if (uniform == null || uniform.rows != rows || uniform.columns != columns || (uniform.kind != kind && (uniform.kind != Spirv.UINT || columns > 1)) || (count > 1 && uniform.leaf.arrayStride() == 0)) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        count = Math.min(count, uniform.leaf.size() - program.elements[location]);
        if (uniform.resource != null) {
            if (kind == Spirv.INT) units(program, uniform.resource, program.elements[location], count, values);
            else GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        boolean toInteger = kind == Spirv.FLOAT && uniform.kind != Spirv.FLOAT, changed = false;
        int elementStride = uniform.leaf.arrayStride(), columnStride = uniform.leaf.matrixStride(), size = rows * columns * 4;
        for (int offset : uniform.offsets) {
            long out = program.uniformData + offset + (long) program.elements[location] * elementStride;
            for (int i = 0; i < count; i++, out += elementStride) {
                long in = values + (long) i * size;
                for (int column = 0; column < columns; column++) {
                    for (int row = 0; row < rows; row++) {
                        int bits = MemoryUtil.memGetInt(in + (transpose ? row * columns + column : column * rows + row) * 4L);
                        if (toInteger) bits = Float.intBitsToFloat(bits) != 0f ? 1 : 0;
                        long at = out + (long) column * columnStride + row * 4L;
                        if (MemoryUtil.memGetInt(at) == bits) continue;
                        MemoryUtil.memPutInt(at, bits);
                        changed = true;
                    }
                }
            }
        }
        if (!changed) return;
        program.uniformVersion++;
        if (program == GlState.program) GlState.dirty |= Dirty.CONSTANTS;
    }

    private static void units(GlProgram program, Resource resource, int first, int count, long values) {
        boolean image = resource.type == VK12.VK_DESCRIPTOR_TYPE_STORAGE_IMAGE || resource.type == VK12.VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER;
        for (int i = 0; i < count; i++) {
            int unit = MemoryUtil.memGetInt(values + i * 4L);
            if (unit < 0 || unit >= (image ? GlState.IMAGE_UNITS : GlState.UNITS)) {
                GlState.fail(GL11C.GL_INVALID_VALUE);
                return;
            }
            if (resource.points[first + i] == unit) continue;
            resource.points[first + i] = unit;
            if (program == GlState.program) GlState.dirty |= Dirty.DESCRIPTORS;
        }
    }

    private static void get(int name, int location, long out, boolean floats) {
        GlProgram program = linked(name);
        if (program == null) return;
        Uniform uniform = location < 0 || location >= program.byLocation.length ? null : program.byLocation[location];
        if (uniform == null) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        if (uniform.resource != null) {
            putInt(out, uniform.resource.points[program.elements[location]]);
            return;
        }
        long from = program.uniformData + uniform.offsets[0] + (long) program.elements[location] * uniform.leaf.arrayStride();
        for (int column = 0; column < uniform.columns; column++) {
            for (int row = 0; row < uniform.rows; row++, out += 4) {
                int bits = MemoryUtil.memGetInt(from + (long) column * uniform.leaf.matrixStride() + row * 4L);
                boolean isFloat = uniform.kind == Spirv.FLOAT;
                if (floats == isFloat) MemoryUtil.memPutInt(out, bits);
                else if (floats) MemoryUtil.memPutFloat(out, bits);
                else MemoryUtil.memPutInt(out, Math.round(Float.intBitsToFloat(bits)));
            }
        }
    }

    public static void nglGetUniformfv(int program, int location, long out) {
        get(program, location, out, true);
    }

    public static void nglGetUniformiv(int program, int location, long out) {
        get(program, location, out, false);
    }

    public static void nglGetUniformuiv(int program, int location, long out) {
        get(program, location, out, false);
    }

    public static void glUniform1f(int location, float x) {
        MemoryUtil.memPutFloat(VALUES, x);
        set(target(), location, 1, 1, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglUniform1fv(int location, int count, long values) {
        set(target(), location, count, 1, 1, Spirv.FLOAT, false, values);
    }

    public static void glUniform2f(int location, float x, float y) {
        MemoryUtil.memPutFloat(VALUES, x);
        MemoryUtil.memPutFloat(VALUES + 4, y);
        set(target(), location, 1, 2, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglUniform2fv(int location, int count, long values) {
        set(target(), location, count, 2, 1, Spirv.FLOAT, false, values);
    }

    public static void glUniform3f(int location, float x, float y, float z) {
        MemoryUtil.memPutFloat(VALUES, x);
        MemoryUtil.memPutFloat(VALUES + 4, y);
        MemoryUtil.memPutFloat(VALUES + 8, z);
        set(target(), location, 1, 3, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglUniform3fv(int location, int count, long values) {
        set(target(), location, count, 3, 1, Spirv.FLOAT, false, values);
    }

    public static void glUniform4f(int location, float x, float y, float z, float w) {
        MemoryUtil.memPutFloat(VALUES, x);
        MemoryUtil.memPutFloat(VALUES + 4, y);
        MemoryUtil.memPutFloat(VALUES + 8, z);
        MemoryUtil.memPutFloat(VALUES + 12, w);
        set(target(), location, 1, 4, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglUniform4fv(int location, int count, long values) {
        set(target(), location, count, 4, 1, Spirv.FLOAT, false, values);
    }

    public static void glUniform1i(int location, int x) {
        MemoryUtil.memPutInt(VALUES, x);
        set(target(), location, 1, 1, 1, Spirv.INT, false, VALUES);
    }

    public static void nglUniform1iv(int location, int count, long values) {
        set(target(), location, count, 1, 1, Spirv.INT, false, values);
    }

    public static void glUniform2i(int location, int x, int y) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        set(target(), location, 1, 2, 1, Spirv.INT, false, VALUES);
    }

    public static void nglUniform2iv(int location, int count, long values) {
        set(target(), location, count, 2, 1, Spirv.INT, false, values);
    }

    public static void glUniform3i(int location, int x, int y, int z) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        set(target(), location, 1, 3, 1, Spirv.INT, false, VALUES);
    }

    public static void nglUniform3iv(int location, int count, long values) {
        set(target(), location, count, 3, 1, Spirv.INT, false, values);
    }

    public static void glUniform4i(int location, int x, int y, int z, int w) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        MemoryUtil.memPutInt(VALUES + 12, w);
        set(target(), location, 1, 4, 1, Spirv.INT, false, VALUES);
    }

    public static void nglUniform4iv(int location, int count, long values) {
        set(target(), location, count, 4, 1, Spirv.INT, false, values);
    }

    public static void glUniform1ui(int location, int x) {
        MemoryUtil.memPutInt(VALUES, x);
        set(target(), location, 1, 1, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglUniform1uiv(int location, int count, long values) {
        set(target(), location, count, 1, 1, Spirv.UINT, false, values);
    }

    public static void glUniform2ui(int location, int x, int y) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        set(target(), location, 1, 2, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglUniform2uiv(int location, int count, long values) {
        set(target(), location, count, 2, 1, Spirv.UINT, false, values);
    }

    public static void glUniform3ui(int location, int x, int y, int z) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        set(target(), location, 1, 3, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglUniform3uiv(int location, int count, long values) {
        set(target(), location, count, 3, 1, Spirv.UINT, false, values);
    }

    public static void glUniform4ui(int location, int x, int y, int z, int w) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        MemoryUtil.memPutInt(VALUES + 12, w);
        set(target(), location, 1, 4, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglUniform4uiv(int location, int count, long values) {
        set(target(), location, count, 4, 1, Spirv.UINT, false, values);
    }

    public static void nglUniformMatrix2fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 2, 2, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix2x3fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 3, 2, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix2x4fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 4, 2, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix3x2fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 2, 3, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix3fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 3, 3, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix3x4fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 4, 3, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix4x2fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 2, 4, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix4x3fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 3, 4, Spirv.FLOAT, transpose, values);
    }

    public static void nglUniformMatrix4fv(int location, int count, boolean transpose, long values) {
        set(target(), location, count, 4, 4, Spirv.FLOAT, transpose, values);
    }

    public static void glProgramUniform1f(int program, int location, float x) {
        MemoryUtil.memPutFloat(VALUES, x);
        set(linked(program), location, 1, 1, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglProgramUniform1fv(int program, int location, int count, long values) {
        set(linked(program), location, count, 1, 1, Spirv.FLOAT, false, values);
    }

    public static void glProgramUniform2f(int program, int location, float x, float y) {
        MemoryUtil.memPutFloat(VALUES, x);
        MemoryUtil.memPutFloat(VALUES + 4, y);
        set(linked(program), location, 1, 2, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglProgramUniform2fv(int program, int location, int count, long values) {
        set(linked(program), location, count, 2, 1, Spirv.FLOAT, false, values);
    }

    public static void glProgramUniform3f(int program, int location, float x, float y, float z) {
        MemoryUtil.memPutFloat(VALUES, x);
        MemoryUtil.memPutFloat(VALUES + 4, y);
        MemoryUtil.memPutFloat(VALUES + 8, z);
        set(linked(program), location, 1, 3, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglProgramUniform3fv(int program, int location, int count, long values) {
        set(linked(program), location, count, 3, 1, Spirv.FLOAT, false, values);
    }

    public static void glProgramUniform4f(int program, int location, float x, float y, float z, float w) {
        MemoryUtil.memPutFloat(VALUES, x);
        MemoryUtil.memPutFloat(VALUES + 4, y);
        MemoryUtil.memPutFloat(VALUES + 8, z);
        MemoryUtil.memPutFloat(VALUES + 12, w);
        set(linked(program), location, 1, 4, 1, Spirv.FLOAT, false, VALUES);
    }

    public static void nglProgramUniform4fv(int program, int location, int count, long values) {
        set(linked(program), location, count, 4, 1, Spirv.FLOAT, false, values);
    }

    public static void glProgramUniform1i(int program, int location, int x) {
        MemoryUtil.memPutInt(VALUES, x);
        set(linked(program), location, 1, 1, 1, Spirv.INT, false, VALUES);
    }

    public static void nglProgramUniform1iv(int program, int location, int count, long values) {
        set(linked(program), location, count, 1, 1, Spirv.INT, false, values);
    }

    public static void glProgramUniform2i(int program, int location, int x, int y) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        set(linked(program), location, 1, 2, 1, Spirv.INT, false, VALUES);
    }

    public static void nglProgramUniform2iv(int program, int location, int count, long values) {
        set(linked(program), location, count, 2, 1, Spirv.INT, false, values);
    }

    public static void glProgramUniform3i(int program, int location, int x, int y, int z) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        set(linked(program), location, 1, 3, 1, Spirv.INT, false, VALUES);
    }

    public static void nglProgramUniform3iv(int program, int location, int count, long values) {
        set(linked(program), location, count, 3, 1, Spirv.INT, false, values);
    }

    public static void glProgramUniform4i(int program, int location, int x, int y, int z, int w) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        MemoryUtil.memPutInt(VALUES + 12, w);
        set(linked(program), location, 1, 4, 1, Spirv.INT, false, VALUES);
    }

    public static void nglProgramUniform4iv(int program, int location, int count, long values) {
        set(linked(program), location, count, 4, 1, Spirv.INT, false, values);
    }

    public static void glProgramUniform1ui(int program, int location, int x) {
        MemoryUtil.memPutInt(VALUES, x);
        set(linked(program), location, 1, 1, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglProgramUniform1uiv(int program, int location, int count, long values) {
        set(linked(program), location, count, 1, 1, Spirv.UINT, false, values);
    }

    public static void glProgramUniform2ui(int program, int location, int x, int y) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        set(linked(program), location, 1, 2, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglProgramUniform2uiv(int program, int location, int count, long values) {
        set(linked(program), location, count, 2, 1, Spirv.UINT, false, values);
    }

    public static void glProgramUniform3ui(int program, int location, int x, int y, int z) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        set(linked(program), location, 1, 3, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglProgramUniform3uiv(int program, int location, int count, long values) {
        set(linked(program), location, count, 3, 1, Spirv.UINT, false, values);
    }

    public static void glProgramUniform4ui(int program, int location, int x, int y, int z, int w) {
        MemoryUtil.memPutInt(VALUES, x);
        MemoryUtil.memPutInt(VALUES + 4, y);
        MemoryUtil.memPutInt(VALUES + 8, z);
        MemoryUtil.memPutInt(VALUES + 12, w);
        set(linked(program), location, 1, 4, 1, Spirv.UINT, false, VALUES);
    }

    public static void nglProgramUniform4uiv(int program, int location, int count, long values) {
        set(linked(program), location, count, 4, 1, Spirv.UINT, false, values);
    }

    public static void nglProgramUniformMatrix2fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 2, 2, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix2x3fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 3, 2, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix2x4fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 4, 2, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix3x2fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 2, 3, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix3fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 3, 3, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix3x4fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 4, 3, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix4x2fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 2, 4, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix4x3fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 3, 4, Spirv.FLOAT, transpose, values);
    }

    public static void nglProgramUniformMatrix4fv(int program, int location, int count, boolean transpose, long values) {
        set(linked(program), location, count, 4, 4, Spirv.FLOAT, transpose, values);
    }
}
