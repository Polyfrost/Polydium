package org.polyfrost.polydium.client.perf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.opengl.GL11C;
import org.polyfrost.polydium.client.PolydiumConfig;
import org.polyfrost.polydium.client.PolydiumToggles;

/**
 * Turns Direct Rendering on by default for GPUs with little memory bandwidth, where the end-of-frame copy costs the most. The
 * default follows the GPU until the user changes the toggle, after which it is left alone.
 */
public final class DirectRenderingDefault {
    private static final Pattern LOW_BANDWIDTH = Pattern.compile(String.join("|",
        "intel(?!.*(arc\\W*(tm\\W*)?(pro )?(a\\d{2,3}|b[5-9]\\d{1,2})|\\((dg2|bmg)\\b))",
        "radeon(?!.*\\brx ?\\d).*graphics(?!.*\\b(llvm|drm)\\b)",
        "\\b(raven2?|picasso|renoir|cezanne|lucienne|barcelo|vangogh|rembrandt|raphael|mendocino|phoenix|strix|krackan"
            + "|carrizo|stoney|kaveri|kabini|mullins|gfx90[29c]|gfx103[3567]|gfx1103|gfx115\\d)",
        "radeon\\W*(tm\\W*)?\\d{3}m\\b", "rx ?5[56]0\\b", "rx ?6[45]00\\b",
        "\\bgt \\d", "geforce \\d{3}m\\b", "\\bmx ?\\d", "\\d{3}mx\\b", "gtx (\\d{3}m?\\b|1050|1630|1650)"
    ), Pattern.CASE_INSENSITIVE);
    private static final String USER_SET = "user";

    private DirectRenderingDefault() {
    }

    /** Must run on the render thread with the OpenGL context current, after the config has loaded. */
    public static void apply() {
        String last = read();
        if (USER_SET.equals(last))
            return;
        if (last != null && PolydiumToggles.directRendering != Boolean.parseBoolean(last)) {
            write(USER_SET);
            return;
        }
        boolean enable = shouldEnable(GL11C.glGetString(GL11C.GL_RENDERER));
        if (PolydiumToggles.directRendering != enable) {
            PolydiumToggles.directRendering = enable;
            PolydiumConfig.INSTANCE.save();
        }
        if (!String.valueOf(enable).equals(last))
            write(String.valueOf(enable));
    }

    static boolean shouldEnable(String renderer) {
        return !System.getProperty("os.name").startsWith("Mac") && isLowBandwidth(renderer);
    }

    static boolean isLowBandwidth(String renderer) {
        return renderer != null && LOW_BANDWIDTH.matcher(renderer).find();
    }

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("polydium").resolve("direct-rendering-auto");
    }

    private static String read() {
        try {
            return Files.readString(file()).trim();
        } catch (IOException e) {
            return null;
        }
    }

    private static void write(String state) {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), state);
        } catch (IOException ignored) {
        }
    }
}
