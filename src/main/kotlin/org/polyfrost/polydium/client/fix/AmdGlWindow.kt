package org.polyfrost.polydium.client.fix

//? if >= 26.3 {
import net.caffeinemc.mods.sodium.client.compatibility.environment.probe.GraphicsAdapterProbe
import net.caffeinemc.mods.sodium.client.compatibility.environment.probe.GraphicsAdapterVendor
import net.caffeinemc.mods.sodium.client.platform.windows.WindowsFileVersion
import net.caffeinemc.mods.sodium.client.platform.windows.api.d3dkmt.D3DKMT
import org.lwjgl.opengl.WGL
import org.lwjgl.sdl.SDLProperties
import org.lwjgl.sdl.SDLVideo
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.Platform
import org.lwjgl.system.windows.GDI32
import org.lwjgl.system.windows.PIXELFORMATDESCRIPTOR
import org.lwjgl.system.windows.WinBase
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

object AmdGlWindow {
    private val LOGGER = LoggerFactory.getLogger("polydium/amd-gl-window")
    private const val AMD_DRIVER = "atio6axx.dll"

    private var contextKept = false

    private fun hasHangingDriver(): Boolean {
        if (Platform.get() != Platform.WINDOWS || !Mods.loaded("sodium") || java.lang.Boolean.getBoolean("polydium.noAmdGlWindow"))
            return false
        return attempt("Could not read the AMD OpenGL driver version", false) {
            val adapters = GraphicsAdapterProbe.getAdapters().filterIsInstance<D3DKMT.WDDMAdapterInfo>().filter { it.openglIcdFilePath() != null }
            val (amd, others) = adapters.partition { it.vendor() == GraphicsAdapterVendor.AMD }
            amd.any { hangs(it.openglIcdVersion()) } && others.none { WinBase.GetModuleHandle(null, it.openGlIcdName) != 0L }
        }
    }

    private fun hangs(version: WindowsFileVersion?): Boolean =
        version != null && version.x() == 32 && version.y() == 0 && (version.z() == 32029 || version.z() == 32031)

    private inline fun <T> attempt(failure: String, fallback: T, action: () -> T): T =
        try {
            action()
        } catch (e: RuntimeException) {
            LOGGER.warn(failure, e)
            fallback
        } catch (e: LinkageError) {
            LOGGER.warn(failure, e)
            fallback
        }

    @JvmStatic fun keepContext() {
        if (contextKept || !hasHangingDriver())
            return
        contextKept = attempt("Could not keep an OpenGL context", false) { createKeptContext() }
        if (contextKept)
            LOGGER.info("Keeping an OpenGL context while SDL loads the driver")
        else
            LOGGER.warn("Letting SDL load the driver without a kept OpenGL context")
    }

    private fun createKeptContext(): Boolean {
        val window = createHiddenWindow()
        if (window == 0L)
            return false
        var kept = false
        try {
            val hdc = windowPointer(window, SDLVideo.SDL_PROP_WINDOW_WIN32_HDC_POINTER)
            val context = if (setBasicPixelFormat(hdc) && hasHangingDriver()) WGL.wglCreateContext(null, hdc) else 0L
            if (context != 0L) {
                kept = WinBase.GetModuleHandle(null, AMD_DRIVER) != 0L && WinBase.LoadLibrary(null, "opengl32.dll") != 0L
                if (!kept)
                    WGL.wglDeleteContext(null, context)
                else if (WGL.wglMakeCurrent(null, hdc, context))
                    WGL.wglMakeCurrent(null, 0L, 0L)
            }
        } finally {
            if (!kept)
                SDLVideo.SDL_DestroyWindow(window)
        }
        return kept
    }

    private fun setBasicPixelFormat(hdc: Long): Boolean =
        MemoryStack.stackPush().use { stack ->
            val descriptor = PIXELFORMATDESCRIPTOR.calloc(stack)
                .nSize(PIXELFORMATDESCRIPTOR.SIZEOF.toShort())
                .nVersion(1)
                .dwFlags(GDI32.PFD_DRAW_TO_WINDOW or GDI32.PFD_SUPPORT_OPENGL or GDI32.PFD_DOUBLEBUFFER)
                .iPixelType(GDI32.PFD_TYPE_RGBA)
                .cColorBits(32)
                .cDepthBits(24)
            val format = GDI32.ChoosePixelFormat(null, hdc, descriptor)
            format != 0 && GDI32.SetPixelFormat(null, hdc, format, descriptor)
        }

    private fun createHiddenWindow(): Long =
        SDLVideo.SDL_CreateWindow("", 10, 10, SDLVideo.SDL_WINDOW_HIDDEN or SDLVideo.SDL_WINDOW_UTILITY or SDLVideo.SDL_WINDOW_NOT_FOCUSABLE)

    @JvmStatic fun skipDestroyContext(context: Long): Boolean {
        if (!contextKept)
            return false
        if (SDLVideo.SDL_GL_GetCurrentContext() == context)
            SDLVideo.SDL_GL_MakeCurrent(0L, 0L)
        LOGGER.info("Leaving the OpenGL context for Windows to free on exit")
        return true
    }

    private fun windowPointer(window: Long, name: String): Long {
        val pointer = SDLProperties.SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(window), name, 0L)
        check(pointer != 0L) { "SDL window has no $name" }
        return pointer
    }
}
//?}
