//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 1.21.5 {
import net.minecraft.resources.Identifier;
//?}

public final class ShaderSourcePatches {
    private ShaderSourcePatches() {
    }

    //? if >= 1.21.5 {
    private static final String RGSS_SHADER = "shaders/blocks/block_layer_opaque.fsh";
    private static final String RGSS_BLEND = "    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);\n";
    private static final String RGSS_SKIP = "    if (blendFactor == 0.0) {\n        return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);\n    }\n";

    public static String patch(Identifier location, String contents, boolean mark) {
        contents = SkyFarPlane.patch(location, contents, mark);
        contents = DhLodDepth.patchFade(location.toString(), contents);
        return rgssSkip(location, contents);
    }

    private static String rgssSkip(Identifier location, String source) {
        if (!location.getNamespace().equals("sodium") || !location.getPath().equals(RGSS_SHADER)
                || IrisShaders.packInUse()) {
            return source;
        }
        String normalized = source.replace("\r\n", "\n");
        if (!normalized.contains(RGSS_BLEND)) {
            return source;
        }
        return normalized.replace(RGSS_BLEND, RGSS_BLEND + RGSS_SKIP);
    }
    //?}
}
