package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.TextureFilteringMethod;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Sodium's terrain fragment shader with the sampling path chosen when the program is compiled. Without the defines the
 * patched shader is Sodium's own, so a program that never receives them still renders correctly.
 */
public final class TerrainSampling {
    // Iris sorts Sodium's pipelines by looking for "CUTOUT" in their defines, so these must not contain it
    public static final String ISOTROPIC = "POLYDIUM_ISOTROPIC";
    public static final String NO_RGSS = "POLYDIUM_NO_RGSS";

    // String.hashCode of Sodium's own file, in 0.8.9 to 0.9.4. A resource pack may replace it.
    private static final Set<Integer> SOURCE_HASHES = Set.of(1538466090, 866800297, 87329809, 236157075, -1506242559, 94703697, -1050685693, 822355057, -340256842);

    private static final String RGSS_BLEND = "    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);\n";
    private static final String RGSS_SKIP = "    if (blendFactor == 0.0) {\n        return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);\n    }\n";
    private static final String RGSS_UNIFORM = "uniform bool u_UseRGSS;";
    private static final String RGSS_SELECT = "    vec4 color = u_UseRGSS ? sampleRGSS(u_BlockTex, v_TexCoord, u_TexelSize) : sampleNearest(u_BlockTex, v_TexCoord, u_TexelSize);\n";
    private static final String NEAREST_SELECT = "    vec4 color = sampleNearest(u_BlockTex, v_TexCoord, u_TexelSize);\n";
    private static final Pattern GRADIENT_SAMPLE = Pattern.compile("    return textureGrad\\((\\w+), uv, du, dv\\);\n");
    // The sampler adds its own LOD bias to an explicit LOD as well, so the bias must not be added here
    private static final String LOD_SAMPLE = "#ifdef " + ISOTROPIC + """

                vec2 texelDx = du / pixelSize;
                vec2 texelDy = dv / pixelSize;
                float footprint = max(dot(texelDx, texelDx), dot(texelDy, texelDy));
                return textureLod($1, uv, 0.5 * log2(max(footprint, 1e-8)));
            #else
            $0#endif
            """;

    private TerrainSampling() {
    }

    public static TextureFilteringMethod method() {
        return Minecraft.getInstance().options.textureFiltering().get();
    }

    public static void addDefines(@Nullable TextureFilteringMethod method, Consumer<String> defines) {
        if (method == null) {
            return;
        }
        if (method != TextureFilteringMethod.ANISOTROPIC) {
            defines.accept(ISOTROPIC);
        }
        if (method != TextureFilteringMethod.RGSS) {
            defines.accept(NO_RGSS);
        }
    }

    public static String patch(String source) {
        if (!SOURCE_HASHES.contains(source.hashCode())) {
            return source;
        }
        String shader = source.replace(RGSS_BLEND, RGSS_BLEND + RGSS_SKIP);
        shader = GRADIENT_SAMPLE.matcher(shader).replaceFirst(LOD_SAMPLE);
        // Sodium throws when a plain uniform is optimized out of the program, so there the branch has to stay
        if (!shader.contains(RGSS_UNIFORM)) {
            shader = shader.replace(RGSS_SELECT, "#ifdef " + NO_RGSS + "\n" + NEAREST_SELECT + "#else\n" + RGSS_SELECT + "#endif\n");
        }
        return shader;
    }
}
//?}
