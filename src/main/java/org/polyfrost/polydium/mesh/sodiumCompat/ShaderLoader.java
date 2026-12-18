/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/sodiumCompat/ShaderLoader.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
//~ identifier
package org.polyfrost.polydium.mesh.sodiumCompat;

//? if >= 26.3
import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.config.MeshOcclusion;
import org.polyfrost.polydium.mesh.config.StatisticsLoggingLevel;
import org.polyfrost.polydium.mesh.config.TranslucencySortingLevel;
import org.polyfrost.polydium.mesh.util.GlslPreprocessor;
//? if >= 1.21.4 {
import net.minecraft.client.renderer.ShaderDefines;
//?} else
/*import org.polyfrost.polydium.mesh.util.ShaderDefines;*/
import net.minecraft.resources.Identifier;

public class ShaderLoader {
    public static String parse(Identifier path) {
        return parse(path, ShaderDefines.builder());
    }

    public static String parse(Identifier path, ShaderDefines.Builder builder) {
        if (Nvidium.IS_DEBUG) {
            builder.define("DEBUG");
        }

        for (int i = 1; i <= Nvidium.config.statistics_level.ordinal(); i++) {
            builder.define("STATISTICS_"+StatisticsLoggingLevel.values()[i].name());
        }

        if (Nvidium.config.translucency_sorting_level.ordinal() >= TranslucencySortingLevel.SECTIONS.ordinal()) {
            builder.define("TRANSLUCENCY_SORTING_SECTIONS");
        }
        if (Nvidium.config.translucency_sorting_level == TranslucencySortingLevel.QUADS) {
            builder.define("TRANSLUCENCY_SORTING_QUADS");
        }
        if (Nvidium.config.translucency_sorting_level == TranslucencySortingLevel.SODIUM) {
            builder.define("TRANSLUCENCY_SORTING_SODIUM");
        }

        if (Nvidium.config.mesh_occlusion == MeshOcclusion.SODIUM) {
            builder.define("SODIUM_OCCLUSION");
        }

        if (Nvidium.config.render_fog) {
            builder.define("RENDER_FOG");
        }

        if (Nvidium.config.use_sodium_vertex_format) {
            builder.define("USE_SODIUM_VERTEX_FORMAT");
        }
        if (Nvidium.config.cull_degenerate_triangles) {
            builder.define("CULL_DEGENERATE_TRIANGLES");
        }
        if (Nvidium.config.use_nv_fragment_shader_barycentric && Nvidium.GL_BARYCENTRIC) {
            builder.define("USE_NV_FRAGMENT_SHADER_BARYCENTRIC");
        }

        //? if >= 26.3 {
        if (RenderSystem.getDevice().getDeviceInfo().isZZeroToOne()) {
            builder.define("RENDERPEARL_DEPTH_IS_ZERO_TO_ONE");
        }
        //?}

        builder.define("LOW_ALPHA_CUTOFF", Nvidium.lowAlphaCutoff());
        builder.define("TEXTURE_MAX_SCALE", String.valueOf(NvidiumCompactChunkVertex.TEXTURE_MAX_VALUE));

        GlslPreprocessor preprocessor = new GlslPreprocessor(builder.build());
        return preprocessor.process(path);
    }
}
