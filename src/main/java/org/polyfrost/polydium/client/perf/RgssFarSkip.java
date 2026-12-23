package org.polyfrost.polydium.client.perf;

//? if >= 26.2 && < 26.3
//import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 26.2 {
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.apache.commons.io.IOUtils;
//?}
import org.polyfrost.polydium.client.PolydiumToggles;
//? if >= 26.1 && < 26.2
//import org.polyfrost.polydium.vulkan.VulkanActive;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

//? if >= 26.2 {
import java.io.IOException;
import java.io.Reader;
//?}
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * With RGSS texture filtering, Sodium's terrain shader returns mix(nearest, rgss, blendFactor). From two texels per
 * pixel on, blendFactor is exactly 1.0 and the nearest sample is multiplied by zero, so the patched shader returns the
 * RGSS colour before taking it. The samples use explicit LODs or gradients, so the branch needs no derivatives.
 *
 * The switch works without a shader reload: u_UseRGSS, a bool that Sodium writes as an int, is read as an integer and
 * carries 2 for "RGSS with the skip". An unpatched shader still reads 2 as true, so the skip is only on when the log has
 * both lines: "Patched Sodium's terrain shader" (from patch) and "Skipping the unused sample" (from flag). On Polydium's
 * Vulkan renderer (1.21.11 and 26.1) the shader is its own and has the branch built in, so only the second line appears there.
 *
 * Sodium 0.9 has the flag in the uniform block its vertex shader declares too. Reading it as another type in the fragment
 * shader alone is fine in SPIR-V, but before 26.3 OpenGL links the GLSL itself and refuses blocks that differ, so there
 * Sodium 0.9 only gets the skip on Vulkan.
 */
public final class RgssFarSkip {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");
    private static final AtomicBoolean MISSED = new AtomicBoolean();
    private static final AtomicBoolean PATCHED = new AtomicBoolean();
    private static final Pattern BOOL = Pattern.compile("\\bbool\\b");
    private static final Pattern ONLY_BLOCK = Pattern.compile("\\s*layout\\(std140\\) uniform \\w+ \\{(?:\\s*\\w+ \\w+;)*\\s*};\\s*");
    private static boolean announced;

    // Sodium 0.9 has the flag in the shared uniform block, 0.8 as a uniform of the fragment shader
    //? if >= 26.2 && < 26.3 {
    /*private static final String BLOCK = "#moj_import <sodium:globals.glsl>\n";
    *///?} else
    private static final String BLOCK = "#include <sodium:globals.glsl>\n";
    private static final String UNIFORM = "uniform bool u_UseRGSS;\n";
    private static final String SELECT = "    vec4 color = u_UseRGSS ? ";
    private static final String BLEND = """
                vec4 nearestColor = sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);

                return mix(nearestColor, rgssColor, blendFactor);
            """;
    private static final String SKIP = """
                if (uint(u_UseRGSS) == 2u && blendFactor == 1.0) {
                    return rgssColor;
                }

            """;

    private RgssFarSkip() {
    }

    /** Adds the skip to Sodium's block_layer_opaque.fsh, or returns the source as it is when any part doesn't match. */
    public static String patch(String source) {
        String text = source.replace("\r\n", "\n");
        boolean block = text.contains(BLOCK);
        String flag = block ? BLOCK : UNIFORM;
        // Any other use may need the flag as a bool
        boolean onlyUse = once(text.replace(UNIFORM, ""), "u_UseRGSS");
        if (!onlyUse || !once(text, flag) || !once(text, SELECT) || !once(text, BLEND)) {
            if (MISSED.compareAndSet(false, true))
                LOGGER.warn("Sodium's terrain shader has changed; not skipping the unused sample on distant terrain");
            return source;
        }
        if (PATCHED.compareAndSet(false, true))
            LOGGER.info("Patched Sodium's terrain shader to skip the unused sample");
        // A bool in a uniform block is a uint in memory and in SPIR-V, so the vertex shader's block still matches. Only this
        // shader's copy of the include changes, not the include itself: other mods' shaders may read the flag as a bool.
        return text.replace(flag, block ? "#define bool uint\n" + BLOCK + "#undef bool\n" : "uniform int u_UseRGSS;\n")
                .replace(SELECT, "    vec4 color = bool(u_UseRGSS) ? ")
                .replace(BLEND, SKIP + BLEND);
    }

    //? if >= 26.1 && < 26.3 {
    /*/^* Whether the terrain shader in use can carry the skip in the shared block: only on Vulkan (see above). ^/
    public static boolean blockUsable() {
        //? if >= 26.2 {
        return "Vulkan".equals(RenderSystem.getDevice().getDeviceInfo().backendName());
        //?} else
        //return VulkanActive.active;
    }
    *///?}

    //? if >= 26.2 {
    /** Whether the include in use is just the uniform block, with the flag as its only bool, so that reading bool as uint there changes nothing else. A resource pack can replace it. */
    public static boolean includeRetypes() {
        return Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath("sodium", "shaders/include/globals.glsl")).map(include -> {
            try (Reader reader = include.openAsReader()) {
                return onlyFlagIsBool(IOUtils.toString(reader));
            } catch (IOException e) {
                return false;
            }
        }).orElse(false);
    }
    //?}

    static boolean onlyFlagIsBool(String include) {
        return ONLY_BLOCK.matcher(include).matches() && include.contains("bool u_UseRGSS;") && BOOL.matcher(include).results().count() == 1;
    }

    private static boolean once(String text, String part) {
        int at = text.indexOf(part);
        return at >= 0 && text.indexOf(part, at + 1) < 0;
    }

    /** What to send as u_UseRGSS: 0 without RGSS, 1 with it, 2 with it and the skip. */
    public static int flag(boolean rgss) {
        if (!rgss)
            return 0;
        if (!PolydiumToggles.rgssFarSkip || IrisShaders.packInUse())
            return 1;
        if (!announced && !MISSED.get()) {
            announced = true;
            LOGGER.info("Skipping the unused sample on distant terrain");
        }
        return 2;
    }
}
