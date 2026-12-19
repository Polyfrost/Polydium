/*
 * Copied from Meshelium (https://github.com/ajz811/Meshelium),
 * common/src/main/java/com/deds/meshelium/vk/MesheliumShaderCompiler.java
 * Copyright (C) 2026 Ded811
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Modified for Polydium: renamed, package moved, compute/task/mesh kinds added, macro overload dropped,
 * #import resolution and defines added, compiles from source strings.
 */
package org.polyfrost.polydium.mesh;

//? if >= 1.21.11 {
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.shaderc.Shaderc;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ShaderCompiler {

    public static final int KIND_COMPUTE = Shaderc.shaderc_compute_shader;
    public static final int KIND_TASK = Shaderc.shaderc_task_shader;
    public static final int KIND_MESH = Shaderc.shaderc_mesh_shader;
    public static final int KIND_FRAGMENT = Shaderc.shaderc_fragment_shader;

    private static final Pattern IMPORT = Pattern.compile("^\\s*#import\\s+<(.*):(.*)>");

    public static final class ShaderCompileException extends RuntimeException {
        public ShaderCompileException(String resourcePath, String detail) {
            super("Failed to compile '" + resourcePath + "': " + detail);
        }

        public ShaderCompileException(String resourcePath, String detail, Throwable cause) {
            super("Failed to compile '" + resourcePath + "': " + detail, cause);
        }
    }

    private ShaderCompiler() {
    }

    public static long compileResourceToModule(VkDevice device, String resourcePath, int shadercKind) {
        return compileToModule(device, resourcePath, loadResource(resourcePath), shadercKind);
    }

    public static long compileToModule(VkDevice device, String name, String source, int shadercKind) {
        long compiler = Shaderc.shaderc_compiler_initialize();
        if (compiler == 0L) {
            throw new ShaderCompileException(name, "shaderc_compiler_initialize returned NULL");
        }
        long options = 0L;
        long result = 0L;
        try {
            options = Shaderc.shaderc_compile_options_initialize();
            if (options == 0L) {
                throw new ShaderCompileException(name, "shaderc_compile_options_initialize returned NULL");
            }
            Shaderc.shaderc_compile_options_set_target_env(options,
                    Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_2);

            result = Shaderc.shaderc_compile_into_spv(compiler, source, shadercKind,
                    name, "main", options);
            if (result == 0L) {
                throw new ShaderCompileException(name, "shaderc_compile_into_spv returned NULL");
            }
            int status = Shaderc.shaderc_result_get_compilation_status(result);
            if (status != Shaderc.shaderc_compilation_status_success) {
                throw new ShaderCompileException(name, "shaderc status " + status + ":\n"
                        + Shaderc.shaderc_result_get_error_message(result));
            }
            ByteBuffer spirv = Shaderc.shaderc_result_get_bytes(result);
            if (spirv == null) {
                throw new ShaderCompileException(name, "successful result carried no SPIR-V bytes");
            }
            return device == null ? 0L : createModule(device, name, spirv);
        } finally {
            if (result != 0L) {
                Shaderc.shaderc_result_release(result);
            }
            if (options != 0L) {
                Shaderc.shaderc_compile_options_release(options);
            }
            Shaderc.shaderc_compiler_release(compiler);
        }
    }

    public static String preprocess(String namespace, String path, List<String> defines) {
        List<String> lines = new ArrayList<>();
        inline(namespace, path, lines);
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("#version")) {
                for (int d = defines.size() - 1; d >= 0; d--) {
                    lines.add(i + 1, "#define " + defines.get(d));
                }
                break;
            }
        }
        return String.join("\n", lines);
    }

    private static void inline(String namespace, String path, List<String> out) {
        for (String line : loadResource("/assets/" + namespace + "/shaders/" + path).split("\n", -1)) {
            Matcher matcher = IMPORT.matcher(line);
            if (matcher.find()) {
                inline(matcher.group(1), matcher.group(2), out);
            } else {
                out.add(line);
            }
        }
    }

    private static long createModule(VkDevice device, String resourcePath, ByteBuffer spirv) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkShaderModuleCreateInfo createInfo = VkShaderModuleCreateInfo.calloc(stack)
                    .sType$Default()
                    .pCode(spirv);
            LongBuffer module = stack.mallocLong(1);
            int vkResult = VK10.vkCreateShaderModule(device, createInfo, null, module);
            if (vkResult != VK10.VK_SUCCESS) {
                throw new ShaderCompileException(resourcePath, "vkCreateShaderModule failed: " + vkResult);
            }
            return module.get(0);
        }
    }

    private static String loadResource(String resourcePath) {
        try (InputStream in = ShaderCompiler.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new ShaderCompileException(resourcePath, "resource not found on the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ShaderCompileException(resourcePath, "I/O error reading resource", e);
        }
    }
}
//?}
