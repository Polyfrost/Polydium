package org.polyfrost.polydium.client.fix

//? if < 26.3 {
/*import ca.weblite.objc.Client
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import org.lwjgl.glfw.GLFW
import org.lwjgl.system.JNI
import org.lwjgl.system.Platform
import org.lwjgl.system.macosx.ObjCRuntime
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

/^*
 * Fullscreen at the desktop video mode on macOS without attaching the window to the monitor.
 *
 * GLFW's Cocoa backend looks the requested mode up in `CGDisplayCopyAllDisplayModes` without
 * `kCGDisplayShowDuplicateLowResolutionModes`. That list leaves out HiDPI and ProMotion variants, so on a
 * Retina display the desktop mode is often missing and GLFW switches the display to the closest low-DPI mode.
 * It then restores and re-applies that mode every time the window is minimized and restored, which auto-iconify
 * does on every focus loss. A borderless window over the monitor frame, with the Dock and menu bar hidden, looks
 * the same as GLFW's monitor window but never changes the display mode.
 ^/
object MacDesktopFullscreen {
    @JvmField val MACOS = Platform.get() == Platform.MACOSX
    private val LOGGER = LoggerFactory.getLogger("polydium/fullscreen")
    private const val HIDE_DOCK_AND_MENU_BAR = 2L or 8L
    private val SEND = if (MACOS) ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend") else 0L
    private val IXERIS_RUN_NOW = ixerisRunNow()

    @Volatile
    private var active = false
    private var restoreDecorated = GLFW.GLFW_TRUE

    @JvmStatic fun active() = active

    @JvmStatic fun enter(window: Long, monitor: Long, width: Int, height: Int) {
        val x = IntArray(1)
        val y = IntArray(1)
        GLFW.glfwGetMonitorPos(monitor, x, y)
        if (!active)
            restoreDecorated = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_DECORATED)
        active = true
        // One task, since Ixeris polls window events between tasks and AppKit would react to a half-applied state.
        // The frame goes last because the other two steps can move the window.
        onMainThread {
            setPresentationOptions(HIDE_DOCK_AND_MENU_BAR)
            GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE)
            GLFW.glfwSetWindowMonitor(window, 0L, x[0], y[0], width, height, GLFW.GLFW_DONT_CARE)
            send(ObjCRuntime.objc_getClass("CATransaction"), "flush")
        }
    }

    @JvmStatic fun leave(window: Long) {
        if (!active)
            return
        active = false
        onMainThread { setPresentationOptions(0L) }
        GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_DECORATED, restoreDecorated)
    }

    private fun setPresentationOptions(options: Long) {
        Client.getInstance().sendProxy("NSApplication", "sharedApplication").send("setPresentationOptions:", options)
    }

    private fun send(receiver: Long, selector: String) = JNI.invokePPP(receiver, ObjCRuntime.sel_getUid(selector), SEND)

    private fun onMainThread(action: Runnable) {
        val pooled = Runnable {
            val pool = send(ObjCRuntime.objc_getClass("NSAutoreleasePool"), "new")
            try {
                action.run()
            } finally {
                send(pool, "drain")
            }
        }
        try {
            if (IXERIS_RUN_NOW != null)
                IXERIS_RUN_NOW.invokeExact(pooled)
            else
                pooled.run()
        } catch (t: Throwable) {
            LOGGER.warn("Could not run an AppKit call for fullscreen", t)
        }
    }

    // AppKit must be called on the main thread, which Ixeris hands to its own event thread
    private fun ixerisRunNow(): MethodHandle? {
        if (!MACOS || !Mods.loaded("ixeris"))
            return null
        return try {
            val api = Class.forName("me.decce.ixeris.api.IxerisApi")
            val instance = api.getMethod("getInstance").invoke(null)
            MethodHandles.publicLookup()
                .findVirtual(api, "runNowOnMainThread", MethodType.methodType(Void.TYPE, Runnable::class.java))
                .bindTo(instance)
        } catch (e: ReflectiveOperationException) {
            LOGGER.warn("Could not find Ixeris' main thread dispatcher", e)
            null
        } catch (e: LinkageError) {
            LOGGER.warn("Could not find Ixeris' main thread dispatcher", e)
            null
        }
    }
}
*///?}
