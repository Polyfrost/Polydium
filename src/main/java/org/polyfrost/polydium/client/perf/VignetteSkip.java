//~ identifier
package org.polyfrost.polydium.client.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.polyfrost.polydium.client.PolydiumToggles;

import java.util.function.Function;

/**
 * Decides when MixinVignetteSkip may leave the HUD vignette out. Its pipeline blends color with ZERO, ONE_MINUS_SRC_COLOR
 * and vanilla's shader multiplies the texture by the vertex color, so an opaque black vertex color writes back every
 * pixel's own color: a fullscreen draw that shows nothing. Any other color, even one step from black, is drawn.
 *
 * Only what the draw does to the frame's alpha is lost, which is what turning vanilla's Vignette option off does too.
 * A pack's own position_tex_color may ignore the vertex color, so the vignette is always drawn then. Render thread only.
 */
public final class VignetteSkip {
    static final int INVISIBLE = 0xFF000000;
    static final String[] SHADERS = {
        "shaders/core/position_tex_color.vsh", "shaders/core/position_tex_color.fsh",
        //? if >= 26.4
        "shaders/include/dynamictransforms.glsl", "shaders/include/projection.glsl",
    };
    private static final String VANILLA_PACK = "vanilla";
    private static Boolean vanillaShaders;

    private VignetteSkip() {
    }

    public static boolean skip(int color) {
        return skip(PolydiumToggles.vignetteSkip, color, VignetteSkip::packOf);
    }

    /** packOf: the pack a shader file comes from, or null when it is missing. Asked once per shader reload. */
    static boolean skip(boolean enabled, int color, Function<String, String> packOf) {
        if (!enabled || color != INVISIBLE)
            return false;
        if (vanillaShaders == null)
            vanillaShaders = allVanilla(packOf);
        return vanillaShaders;
    }

    /** The shaders were just loaded again, maybe from other packs. */
    public static void shadersReloaded() {
        vanillaShaders = null;
    }

    private static boolean allVanilla(Function<String, String> packOf) {
        for (String shader : SHADERS)
            if (!VANILLA_PACK.equals(packOf.apply(shader)))
                return false;
        return true;
    }

    private static String packOf(String shader) {
        return Minecraft.getInstance().getResourceManager().getResource(Identifier.withDefaultNamespace(shader))
                .map(Resource::sourcePackId).orElse(null);
    }
}
