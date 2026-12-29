package org.polyfrost.polydium.gl;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.shaderc.Shaderc;
import org.polyfrost.polydium.client.ReservedWordRetry;
import org.polyfrost.polydium.vulkan.glsl.GlslRelaxer;

/**
 * A stage of OpenGL GLSL compiled to SPIR-V. glslang's relaxed rules turn plain uniforms into a block; what gets lost on the
 * way (initial values, explicit locations and bindings) is read from the source.
 */
final class Glsl {
    static final int POINT_SIZE_CONSTANT = 900;

    private static final Pattern VERSION_BEFORE_450 = Pattern.compile("^#version\\s+(?:[1-3]\\d\\d|4[0-4]\\d)\\b");
    private static final Pattern DEPTH_RANGE = Pattern.compile("\\bgl_DepthRange\\s*\\.\\s*(near|far|diff)\\b");
    private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void)?\\s*\\)");
    private static final Pattern INITIAL_VALUE = Pattern.compile("\\buniform\\s+(?:(?:lowp|mediump|highp)\\s+)?(\\w+)\\s+(\\w+)\\s*(?:\\[[^]]*]\\s*)?=\\s*([^;]+);");
    private static final Pattern LOCATION = Pattern.compile("\\blayout\\s*\\([^)]*\\blocation\\s*=[\\s(]*(\\d+)[^;{]*?\\)\\s*uniform\\s+(?:\\w+\\s+)*(\\w+)\\s*[;\\[=]");
    private static final Pattern BINDING = Pattern.compile("\\blayout\\s*\\([^)]*\\bbinding\\s*=[^;{]*?\\)\\s*(?:\\w+\\s+)*(\\w+)\\s*[;\\[{]");
    private static final Pattern NUMBER = Pattern.compile("(?<![\\w.])-?(?:0[xX][0-9a-fA-F]+|\\d*\\.?\\d+(?:[eE][-+]?\\d+)?|\\d+\\.)|\\b(?:true|false)\\b");

    /**
     * Loads with the first shader.
     */
    private static final class Compiler {
        static final long HANDLE = Shaderc.shaderc_compiler_initialize(), OPTIONS = Shaderc.shaderc_compile_options_initialize();

        static {
            Shaderc.shaderc_compile_options_set_target_env(OPTIONS, Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_2);
            Shaderc.shaderc_compile_options_set_auto_bind_uniforms(OPTIONS, true);
            Shaderc.shaderc_compile_options_set_auto_map_locations(OPTIONS, true);
            // keeps the names
            Shaderc.shaderc_compile_options_set_generate_debug_info(OPTIONS);
            Shaderc.shaderc_compile_options_set_suppress_warnings(OPTIONS);
            // LWJGL 3.3.3 has no binding for this
            long relaxed = Shaderc.getLibrary().getFunctionAddress("shaderc_compile_options_set_vulkan_rules_relaxed");
            if (relaxed == 0) throw new IllegalStateException("This shaderc is too old to compile OpenGL shaders");
            JNI.invokePV(OPTIONS, true, relaxed);
        }
    }

    final int stage;
    final Spirv spirv;
    final Map<String, double[]> initialValues = new HashMap<>();
    /**
     * Explicit locations of plain uniforms.
     */
    final Map<String, Integer> locations = new HashMap<>();
    /**
     * Samplers, images and blocks whose binding in the SPIR-V is from the source rather than made up.
     */
    final Set<String> bound = new HashSet<>();
    private final String source;
    /**
     * The source with macros expanded, where declarations are looked up.
     */
    private final String expanded;
    /**
     * This vertex shader as it has to be in front of a geometry shader.
     */
    private @Nullable Spirv plain;

    Glsl(int stage, String source) throws GlslException {
        this.stage = stage;
        String relaxed = GlslRelaxer.relax(source, true);
        // shortcut: always the default range, pass glDepthRange's values when a mod changes them and reads them back here
        relaxed = DEPTH_RANGE.matcher(relaxed).replaceAll(match -> match.group(1).equals("near") ? "0.0" : "1.0");
        Spirv compiled;
        try {
            compiled = compile(stage, wrap(stage, relaxed, true));
        } catch (GlslException e) {
            // drivers have the functions of later versions in earlier ones too
            String latest = VERSION_BEFORE_450.matcher(relaxed).replaceFirst("#version 450");
            if (latest.equals(relaxed)) throw e;
            relaxed = latest;
            try {
                compiled = compile(stage, wrap(stage, relaxed, true));
            } catch (GlslException ignored) {
                throw e;
            }
        }
        spirv = compiled;
        this.source = relaxed;
        expanded = expand(stage, this.source);
        INITIAL_VALUE.matcher(expanded).results().forEach(match -> initialValues.put(match.group(2), numbers(match.group(3))));
        LOCATION.matcher(expanded).results().forEach(match -> locations.put(match.group(2), Integer.parseInt(match.group(1))));
        BINDING.matcher(expanded).results().forEach(match -> bound.add(match.group(1)));
    }

    // shortcut: takes the numbers of a constructor in order, evaluate the expression when a mod computes an initial value
    private static double[] numbers(String expression) {
        ToIntFunction<String> bool = text -> text.equals("true") ? 1 : text.equals("false") ? 0 : -1;
        return NUMBER.matcher(expression).results().map(MatchResult::group)
                .mapToDouble(text -> bool.applyAsInt(text) >= 0 ? bool.applyAsInt(text) : text.contains("x") || text.contains("X") ? Integer.decode(text) : Double.parseDouble(text))
                .toArray();
    }

    /**
     * Whether an input has {@code layout(location = ...)}.
     */
    boolean explicitVarying(String name) {
        return Pattern.compile("\\blayout\\s*\\([^)]*\\blocation\\b[^)]*\\)\\s*(?:\\w+\\s+)*" + Pattern.quote(name) + "\\s*[;\\[{]").matcher(expanded).find();
    }

    /**
     * SPIR-V of this stage when a geometry shader follows, which then does the depth conversion instead.
     */
    Spirv beforeGeometry() throws GlslException {
        if (plain == null) plain = compile(stage, wrap(stage, source, false));
        return plain;
    }

    /**
     * OpenGL's clip space goes from -1 to 1 in depth and Vulkan's from 0 to 1.
     */
    private static String wrap(int stage, String source, boolean last) {
        String depth = "gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5";
        if (stage == GL32C.GL_GEOMETRY_SHADER) return afterVersion(source, "#define EmitVertex() (" + depth + ", EmitVertex())\n");
        if (stage != GL20C.GL_VERTEX_SHADER) return source;
        if (source.contains("gl_InstanceID")) {
            // glslang has the base instance from 450 on
            source = VERSION_BEFORE_450.matcher(source).replaceFirst("#version 450");
            // the shader may use its own name for the base instance, but Vulkan takes it only once
            source = afterVersion(source, "#extension GL_ARB_shader_draw_parameters : enable\n#define gl_InstanceID (gl_InstanceIndex - gl_BaseInstanceARB)\n#define gl_BaseInstance gl_BaseInstanceARB\n");
        }
        Matcher main = MAIN.matcher(source);
        if (!main.find()) return source;
        // a shader that redeclares gl_PerVertex may leave the point size out
        String size = source.contains("gl_PerVertex") ? "" : "    gl_PointSize = polydium_pointSize;\n";
        return main.replaceAll("void polydium_main()") + "\nlayout(constant_id = " + POINT_SIZE_CONSTANT + ") const float polydium_pointSize = 1.0;\nvoid main() {\n"
                + size + "    polydium_main();\n" + (last ? "    " + depth + ";\n" : "") + "}\n";
    }

    private static String afterVersion(String source, String text) {
        int line = source.indexOf('\n') + 1;
        return source.substring(0, line) + text + source.substring(line);
    }

    private static int kind(int stage) {
        return switch (stage) {
            case GL20C.GL_VERTEX_SHADER -> Shaderc.shaderc_vertex_shader;
            case GL32C.GL_GEOMETRY_SHADER -> Shaderc.shaderc_geometry_shader;
            case GL43C.GL_COMPUTE_SHADER -> Shaderc.shaderc_compute_shader;
            default -> Shaderc.shaderc_fragment_shader;
        };
    }

    private static String expand(int stage, String source) {
        // the first directive is the version
        if (source.lastIndexOf('#') <= 0) return source;
        long result = Shaderc.shaderc_compile_into_preprocessed_text(Compiler.HANDLE, source, kind(stage), "0", "main", Compiler.OPTIONS);
        try {
            ByteBuffer bytes = Shaderc.shaderc_result_get_bytes(result);
            return bytes == null || Shaderc.shaderc_result_get_compilation_status(result) != Shaderc.shaderc_compilation_status_success ? source : MemoryUtil.memUTF8(bytes);
        } finally {
            Shaderc.shaderc_result_release(result);
        }
    }

    private static Spirv compile(int stage, String source) throws GlslException {
        long result = ReservedWordRetry.compile(Compiler.OPTIONS, options -> Shaderc.shaderc_compile_into_spv(Compiler.HANDLE, source, kind(stage), "0", "main", options));
        try {
            if (Shaderc.shaderc_result_get_compilation_status(result) != Shaderc.shaderc_compilation_status_success) {
                String message = Shaderc.shaderc_result_get_error_message(result);
                throw new GlslException((message == null ? "unknown error" : message).replaceAll("(?m)^0:(\\d+): error: ", "ERROR: 0:$1: "));
            }
            ByteBuffer bytes = Shaderc.shaderc_result_get_bytes(result);
            if (bytes == null) throw new GlslException("ERROR: the shader compiled to nothing\n");
            IntBuffer words = bytes.asIntBuffer();
            int[] copy = new int[words.remaining()];
            words.get(copy);
            return new Spirv(copy);
        } finally {
            Shaderc.shaderc_result_release(result);
        }
    }
}
