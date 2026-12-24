package org.polyfrost.polydium.client.fix;

//? if < 26.3 {
/*import ca.weblite.objc.Client;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.JNI;
import org.lwjgl.system.Platform;
import org.lwjgl.system.macosx.ObjCRuntime;
import org.polyfrost.polydium.compat.Mods;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/^*
 * Fullscreen at the desktop video mode on macOS without attaching the window to the monitor.
 * <p>
 * GLFW's Cocoa backend looks the requested mode up in {@code CGDisplayCopyAllDisplayModes} without
 * {@code kCGDisplayShowDuplicateLowResolutionModes}. That list leaves out HiDPI and ProMotion variants, so on a
 * Retina display the desktop mode is often missing and GLFW switches the display to the closest low-DPI mode.
 * It then restores and re-applies that mode every time the window is minimized and restored, which auto-iconify
 * does on every focus loss. A borderless window over the monitor frame, with the Dock and menu bar hidden, looks
 * the same as GLFW's monitor window but never changes the display mode.
 *^/
public final class MacDesktopFullscreen {
    public static final boolean MACOS = Platform.get() == Platform.MACOSX;
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/fullscreen");
    private static final long HIDE_DOCK_AND_MENU_BAR = 2L | 8L;
    private static final long SEND = MACOS ? ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend") : 0L;
    private static final MethodHandle IXERIS_RUN_NOW = ixerisRunNow();
    private static volatile boolean active;
    private static int restoreDecorated = GLFW.GLFW_TRUE;

    private MacDesktopFullscreen() {}

    public static boolean active() {
        return active;
    }

    public static void enter(long window, long monitor, int width, int height) {
        int[] x = new int[1];
        int[] y = new int[1];
        GLFW.glfwGetMonitorPos(monitor, x, y);
        if (!active)
            restoreDecorated = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_DECORATED);
        active = true;
        // One task, since Ixeris polls window events between tasks and AppKit would react to a half-applied state.
        // The frame goes last because the other two steps can move the window.
        onMainThread(() -> {
            setPresentationOptions(HIDE_DOCK_AND_MENU_BAR);
            GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
            GLFW.glfwSetWindowMonitor(window, 0L, x[0], y[0], width, height, GLFW.GLFW_DONT_CARE);
            send(ObjCRuntime.objc_getClass("CATransaction"), "flush");
        });
    }

    public static void leave(long window) {
        if (!active)
            return;
        active = false;
        onMainThread(() -> setPresentationOptions(0L));
        GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, restoreDecorated);
    }

    private static void setPresentationOptions(long options) {
        Client.getInstance().sendProxy("NSApplication", "sharedApplication").send("setPresentationOptions:", options);
    }

    private static long send(long object, String selector) {
        return JNI.invokePPP(object, ObjCRuntime.sel_getUid(selector), SEND);
    }

    private static void onMainThread(Runnable action) {
        Runnable pooled = () -> {
            long pool = send(ObjCRuntime.objc_getClass("NSAutoreleasePool"), "new");
            try {
                action.run();
            } finally {
                send(pool, "drain");
            }
        };
        try {
            if (IXERIS_RUN_NOW != null)
                IXERIS_RUN_NOW.invokeExact(pooled);
            else
                pooled.run();
        } catch (Throwable t) {
            LOGGER.warn("Could not run an AppKit call for fullscreen", t);
        }
    }

    // AppKit must be called on the main thread, which Ixeris hands to its own event thread
    private static MethodHandle ixerisRunNow() {
        if (!MACOS || !Mods.loaded("ixeris"))
            return null;
        try {
            Class<?> api = Class.forName("me.decce.ixeris.api.IxerisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup()
                .findVirtual(api, "runNowOnMainThread", MethodType.methodType(void.class, Runnable.class))
                .bindTo(instance);
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Could not find Ixeris' main thread dispatcher", e);
            return null;
        }
    }
}
*///?}
