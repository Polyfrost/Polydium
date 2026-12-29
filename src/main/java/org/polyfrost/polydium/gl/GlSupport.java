package org.polyfrost.polydium.gl;

import java.util.HashSet;
import java.util.Set;

/**
 * What the translation layer claims to be: OpenGL 4.5 without tessellation, transform feedback, and multisampling, which
 * no known mod needs from it.
 */
public final class GlSupport {
    static final String[] EXTENSIONS = {
            "GL_ARB_base_instance", "GL_ARB_buffer_storage", "GL_ARB_clear_buffer_object", "GL_ARB_clear_texture", "GL_ARB_compute_shader", "GL_ARB_conservative_depth",
            "GL_ARB_copy_buffer", "GL_ARB_copy_image", "GL_ARB_depth_buffer_float", "GL_ARB_depth_clamp", "GL_ARB_direct_state_access", "GL_ARB_draw_buffers_blend",
            "GL_ARB_draw_elements_base_vertex", "GL_ARB_draw_indirect", "GL_ARB_draw_instanced", "GL_ARB_explicit_attrib_location", "GL_ARB_explicit_uniform_location",
            "GL_ARB_framebuffer_object", "GL_ARB_gpu_shader5", "GL_ARB_half_float_pixel", "GL_ARB_half_float_vertex", "GL_ARB_indirect_parameters", "GL_ARB_instanced_arrays",
            "GL_ARB_internalformat_query", "GL_ARB_invalidate_subdata", "GL_ARB_map_buffer_range", "GL_ARB_multi_bind", "GL_ARB_multi_draw_indirect", "GL_ARB_occlusion_query2",
            "GL_ARB_pixel_buffer_object", "GL_ARB_sampler_objects", "GL_ARB_shader_bit_encoding", "GL_ARB_shader_draw_parameters", "GL_ARB_shader_image_load_store",
            "GL_ARB_shader_image_size", "GL_ARB_shader_storage_buffer_object", "GL_ARB_shading_language_420pack", "GL_ARB_shading_language_packing", "GL_ARB_stencil_texturing",
            "GL_ARB_sync", "GL_ARB_texture_barrier", "GL_ARB_texture_buffer_range", "GL_ARB_texture_filter_anisotropic", "GL_ARB_texture_float", "GL_ARB_texture_gather",
            "GL_ARB_texture_non_power_of_two", "GL_ARB_texture_query_levels", "GL_ARB_texture_rg", "GL_ARB_texture_storage", "GL_ARB_texture_swizzle", "GL_ARB_texture_view",
            "GL_ARB_timer_query", "GL_ARB_uniform_buffer_object", "GL_ARB_vertex_array_object", "GL_ARB_vertex_attrib_binding", "GL_ARB_vertex_buffer_object",
            "GL_ARB_vertex_type_2_10_10_10_rev", "GL_EXT_debug_label", "GL_EXT_debug_marker", "GL_EXT_framebuffer_blit", "GL_EXT_framebuffer_object",
            "GL_EXT_texture_compression_s3tc", "GL_EXT_texture_filter_anisotropic", "GL_EXT_texture_storage", "GL_KHR_debug"};

    /**
     * Versions and extensions in LWJGL's notation.
     */
    public static final Set<String> SUPPORTED = new HashSet<>(Set.of(EXTENSIONS));

    static {
        for (int version : new int[]{11, 12, 13, 14, 15, 20, 21, 30, 31, 32, 33, 40, 41, 42, 43, 44, 45}) SUPPORTED.add("OpenGL" + version);
    }

    private GlSupport() {
    }
}
