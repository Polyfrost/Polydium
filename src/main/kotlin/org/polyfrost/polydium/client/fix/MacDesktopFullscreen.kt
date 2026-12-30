package org.polyfrost.polydium.client.fix

//? if < 26.3 {
/*import ca.weblite.objc.Client
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW
import org.lwjgl.system.JNI
import org.lwjgl.system.Platform
import org.lwjgl.system.macosx.ObjCRuntime
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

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

    @JvmStatic fun enter(window: Long, monitor: Long) {
        val desktop = GLFW.glfwGetVideoMode(monitor) ?: return
        val width = desktop.width()
        val height = desktop.height()
        val x = IntArray(1)
        val y = IntArray(1)
        GLFW.glfwGetMonitorPos(monitor, x, y)
        if (!active)
            restoreDecorated = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_DECORATED)
        active = true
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
        val resizable = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_RESIZABLE)
        GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_RESIZABLE, GLFW.GLFW_FALSE)
        GLFW.glfwSetWindowAttrib(window, GLFW.GLFW_RESIZABLE, resizable)
        Minecraft.getInstance().updateTitle()
    }

    @JvmStatic fun show(window: Long) {
        if (MACOS && GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_VISIBLE) == GLFW.GLFW_FALSE)
            GLFW.glfwShowWindow(window)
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
