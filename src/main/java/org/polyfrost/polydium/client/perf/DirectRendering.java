package org.polyfrost.polydium.client.perf;

import java.util.ArrayList;
import java.util.List;
import net.irisshaders.iris.api.v0.IrisApi;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.compat.Mods;

/**
 * Draws the main render target straight into the window's back buffer on OpenGL, so the end-of-frame copy to the window is skipped.
 * <p>
 * A frame only renders this way when nothing in it needs to read the main target back. Anything that samples or copies the main
 * target calls {@link #mainRead}, which keeps the next frame on the offscreen target. The first frame that starts reading it is
 * therefore drawn wrong once, the same trade-off Argentum makes on 1.8.9.
 */
public final class DirectRendering {
    // These read the main target through raw GL, which mainRead never sees.
    private static final boolean BLOCKED = Mods.loaded("distanthorizons") || Mods.loaded("voxy") || Mods.loaded("replaymod");
    private static final boolean IRIS = Mods.loaded("iris");
    private static final List<Runnable> AFTER_OFFSCREEN_FRAME = new ArrayList<>();

    //? if >= 1.21.5 {
    private static boolean glBackend;
    private static boolean windowDepth = true;
    //?} else {
    /*private static final boolean glBackend = true;
    *///?}
    private static boolean defaultApplied;
    private static boolean inFrame;
    private static boolean active;
    private static boolean offscreenRequested;
    private static boolean runningTasks;
    private static boolean ignoreReads;
    private static boolean windowPass;
    private static boolean drewToWindow;
    private static boolean windowPresent;
    private static Object mainColor;
    private static Object mainDepth;

    private DirectRendering() {
    }

    //? if >= 1.21.5 {
    public static void glBackend(int windowDepthBits) {
        glBackend = true;
        // The main target's depth is 32-bit float. The window's depth buffer must not lose much more precision than that.
        windowDepth = windowDepthBits >= 24;
    }
    //?}

    public static boolean enabled() {
        return PolydiumToggles.directRendering && glBackend /*? if >= 1.21.5 {*/&& windowDepth/*?}*/ && !BLOCKED;
    }

    public static boolean active() {
        return active;
    }

    /**
     * Whether a read of the finished main target has to wait for {@link #runAfterOffscreenFrame}: the current frame is drawn into
     * the window, or no frame is being drawn and the main target may hold an old frame.
     */
    public static boolean mustDeferRead() {
        return enabled() && !runningTasks && (active || !inFrame);
    }

    public static void beginFrame(boolean screenOpen, Object color, Object depth) {
        if (!defaultApplied && glBackend) {
            defaultApplied = true;
            DirectRenderingDefault.apply();
        }
        inFrame = true;
        active = enabled() && !screenOpen && !offscreenRequested && AFTER_OFFSCREEN_FRAME.isEmpty() && !(IRIS && Iris.packInUse());
        offscreenRequested = false;
        drewToWindow = false;
        mainColor = color;
        mainDepth = depth;
    }

    /**
     * Ends the frame right before the main target would be copied to the window.
     *
     * @return whether the frame was drawn into the window, so the copy must be skipped
     */
    public static boolean endFrame() {
        // Without a single draw sent to the window, the frame is in the main target after all and still has to be copied.
        boolean direct = active && drewToWindow;

        windowPresent = direct;
        inFrame = false;
        active = false;
        windowPass = false;

        if (!direct && !AFTER_OFFSCREEN_FRAME.isEmpty()) {
            List<Runnable> tasks = List.copyOf(AFTER_OFFSCREEN_FRAME);

            AFTER_OFFSCREEN_FRAME.clear();
            runningTasks = true;

            try {
                tasks.forEach(Runnable::run);
            } finally {
                runningTasks = false;
            }
        }

        return direct;
    }

    /**
     * Whether the window copy that the frame just ended with must be skipped. Clears the answer, so it is used once.
     */
    public static boolean takeWindowPresent() {
        boolean present = windowPresent;

        windowPresent = false;
        return present;
    }

    public static void requestOffscreen() {
        offscreenRequested = true;
    }

    /**
     * Runs a read of the finished main target at the end of the next frame that is drawn offscreen.
     */
    public static void runAfterOffscreenFrame(Runnable task) {
        AFTER_OFFSCREEN_FRAME.add(task);
    }

    public static boolean isMainColor(Object texture) {
        return texture != null && texture == mainColor;
    }

    public static boolean isMainDepth(Object texture) {
        return texture != null && texture == mainDepth;
    }

    /**
     * Picks where a render pass or clear with these attachments draws.
     *
     * @return whether it should draw into the window instead of the attachments
     */
    public static boolean targetsWindow(Object color, Object depth) {
        boolean mainColor = isMainColor(color);
        boolean mainDepth = isMainDepth(depth);

        // Pairing one main attachment with another texture needs the real main textures.
        if (mainColor ? depth != null && !mainDepth : mainDepth)
            offscreenRequested = true;

        windowPass = active && mainColor && (depth == null || mainDepth);

        if (windowPass)
            drewToWindow = true;

        return windowPass;
    }

    public static void drewToWindow() {
        drewToWindow = true;
    }

    public static boolean windowPass() {
        return windowPass;
    }

    /**
     * Stops {@link #mainRead} from keeping the next frame offscreen, for internal reads that already wait for an offscreen frame.
     */
    public static void ignoreReads(boolean ignore) {
        ignoreReads = ignore;
    }

    public static void mainRead(Object texture) {
        if (!ignoreReads && (isMainColor(texture) || isMainDepth(texture)))
            offscreenRequested = true;
    }

    private static final class Iris {
        static boolean packInUse() {
            return IrisApi.getInstance().isShaderPackInUse();
        }
    }
}
