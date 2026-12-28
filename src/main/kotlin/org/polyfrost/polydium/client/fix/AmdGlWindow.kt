package org.polyfrost.polydium.client.fix

//? if >= 26.3 {
import net.caffeinemc.mods.sodium.client.compatibility.environment.probe.GraphicsAdapterProbe
import net.caffeinemc.mods.sodium.client.compatibility.environment.probe.GraphicsAdapterVendor
import net.caffeinemc.mods.sodium.client.compatibility.workarounds.amd.AmdWorkarounds
import net.caffeinemc.mods.sodium.client.platform.windows.WindowsFileVersion
import net.caffeinemc.mods.sodium.client.platform.windows.api.d3dkmt.D3DKMT
import org.lwjgl.opengl.WGL
import org.lwjgl.sdl.SDLError
import org.lwjgl.sdl.SDLProperties
import org.lwjgl.sdl.SDLVideo
import org.lwjgl.system.JNI
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.Platform
import org.lwjgl.system.windows.GDI32
import org.lwjgl.system.windows.PIXELFORMATDESCRIPTOR
import org.lwjgl.system.windows.WinBase
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

object AmdGlWindow {
    private val LOGGER = LoggerFactory.getLogger("polydium/amd-gl-window")
    private const val AMD_DRIVER = "atio6axx.dll"

    private const val WGL_DRAW_TO_WINDOW = 0x2001
    private const val WGL_ACCELERATION = 0x2003
    private const val WGL_DOUBLE_BUFFER = 0x2011
    private const val WGL_RED_BITS = 0x2015
    private const val WGL_GREEN_BITS = 0x2017
    private const val WGL_BLUE_BITS = 0x2019
    private const val WGL_ALPHA_BITS = 0x201B
    private const val WGL_DEPTH_BITS = 0x2022
    private const val WGL_FULL_ACCELERATION = 0x2027
    private const val WGL_FRAMEBUFFER_SRGB_CAPABLE = 0x20A9

    private const val WGL_CONTEXT_MAJOR_VERSION = 0x2091
    private const val WGL_CONTEXT_MINOR_VERSION = 0x2092
    private const val WGL_CONTEXT_FLAGS = 0x2094
    private const val WGL_CONTEXT_PROFILE_MASK = 0x9126
    private const val WGL_CONTEXT_OPENGL_NO_ERROR = 0x31B3

    private val driver: Long by lazy { if (hasHangingDriver()) WinBase.GetModuleHandle(null, AMD_DRIVER) else 0L }
    private var pixelFormat = 0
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

    @JvmStatic fun createWindow(title: CharSequence?, width: Int, height: Int, flags: Long): Long {
        if (driver == 0L)
            return 0L
        val window = attempt("Could not create the window without a temporary OpenGL context", 0L) {
            createWithCopiedFormat(title, width, height, flags)
        }
        if (window == 0L)
            LOGGER.warn("Letting SDL create the window: {}", SDLError.SDL_GetError())
        else
            LOGGER.info("Created window \"{}\" without a temporary OpenGL context, pixel format {}", title, pixelFormat)
        return window
    }

    @JvmStatic fun createContext(window: Long): Long {
        if (driver == 0L)
            return 0L
        val context = attempt("Could not create the OpenGL context without a temporary one", 0L) { createDirectly(window) }
        if (context == 0L)
            LOGGER.warn("Letting SDL create the OpenGL context")
        else
            LOGGER.info("Created the OpenGL context without a temporary one")
        return context
    }

    @JvmStatic fun skipDestroyContext(context: Long): Boolean {
        if (!contextKept)
            return false
        if (SDLVideo.SDL_GL_GetCurrentContext() == context)
            SDLVideo.SDL_GL_MakeCurrent(0L, 0L)
        LOGGER.info("Leaving the OpenGL context for Windows to free on exit")
        return true
    }

    private fun createWithCopiedFormat(title: CharSequence?, width: Int, height: Int, flags: Long): Long {
        val donor = createHiddenWindow()
        if (donor == 0L)
            return 0L
        var properties = 0
        try {
            if (!setPixelFormat(windowPointer(donor, SDLVideo.SDL_PROP_WINDOW_WIN32_HDC_POINTER)))
                return 0L
            properties = SDLProperties.SDL_CreateProperties()
            if (properties == 0)
                return 0L
            if (!title.isNullOrEmpty())
                SDLProperties.SDL_SetStringProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_TITLE_STRING, title)
            SDLProperties.SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_WIDTH_NUMBER, width.toLong())
            SDLProperties.SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_HEIGHT_NUMBER, height.toLong())
            SDLProperties.SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_FLAGS_NUMBER, flags)
            val donorHandle = windowPointer(donor, SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER)
            if (!SDLProperties.SDL_SetPointerProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_WIN32_PIXEL_FORMAT_HWND_POINTER, donorHandle))
                return 0L
            AmdWorkarounds.applyEnvironmentChanges()
            try {
                return SDLVideo.SDL_CreateWindowWithProperties(properties)
            } finally {
                AmdWorkarounds.undoEnvironmentChanges()
            }
        } finally {
            if (properties != 0)
                SDLProperties.SDL_DestroyProperties(properties)
            SDLVideo.SDL_DestroyWindow(donor)
        }
    }

    private fun windowPointer(window: Long, name: String): Long {
        val pointer = SDLProperties.SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(window), name, 0L)
        check(pointer != 0L) { "SDL window has no $name" }
        return pointer
    }

    private fun setPixelFormat(hdc: Long): Boolean =
        MemoryStack.stackPush().use { stack ->
            if (pixelFormat == 0)
                pixelFormat = choosePixelFormat(stack, hdc)
            val descriptor = PIXELFORMATDESCRIPTOR.calloc(stack).nSize(PIXELFORMATDESCRIPTOR.SIZEOF.toShort())
            pixelFormat != 0 &&
                GDI32.DescribePixelFormat(null, hdc, pixelFormat, descriptor) != 0 &&
                GDI32.SetPixelFormat(null, hdc, pixelFormat, descriptor)
        }

    private fun choosePixelFormat(stack: MemoryStack, hdc: Long): Int {
        val choose = driverFunction(stack, "wglChoosePixelFormatARB")
        if (choose == 0L)
            return 0
        val attributes = intArrayOf(
            WGL_DRAW_TO_WINDOW, 1,
            WGL_RED_BITS, 8,
            WGL_GREEN_BITS, 8,
            WGL_BLUE_BITS, 8,
            WGL_ALPHA_BITS, 8,
            WGL_DOUBLE_BUFFER, 1,
            WGL_DEPTH_BITS, 16,
            WGL_ACCELERATION, WGL_FULL_ACCELERATION,
            if (attribute(stack, SDLVideo.SDL_GL_FRAMEBUFFER_SRGB_CAPABLE) != 0) WGL_FRAMEBUFFER_SRGB_CAPABLE else 0, 1,
            0,
        )
        val format = IntArray(1)
        val count = IntArray(1)
        val chosen = JNI.callPPPPPI(hdc, attributes, FloatArray(1), 1, format, count, choose) != 0 && count[0] > 0
        return if (chosen) format[0] else 0
    }

    private fun createDirectly(window: Long): Long {
        val hdc = windowPointer(window, SDLVideo.SDL_PROP_WINDOW_WIN32_HDC_POINTER)
        MemoryStack.stackPush().use { stack ->
            val create = driverFunction(stack, "wglCreateContextAttribsARB")
            if (create == 0L)
                return 0L
            val share = attribute(stack, SDLVideo.SDL_GL_SHARE_WITH_CURRENT_CONTEXT) != 0
            val sharedContext = if (share) SDLVideo.SDL_GL_GetCurrentContext() else 0L
            val noError = attribute(stack, SDLVideo.SDL_GL_CONTEXT_NO_ERROR) != 0
            var context = JNI.callPPPP(hdc, sharedContext, contextAttributes(stack, noError), create)
            if (context == 0L && noError)
                context = JNI.callPPPP(hdc, sharedContext, contextAttributes(stack, false), create)
            return if (context != 0L && SDLVideo.SDL_GL_MakeCurrent(window, context)) context else 0L
        }
    }

    private fun contextAttributes(stack: MemoryStack, noError: Boolean): IntArray =
        intArrayOf(
            WGL_CONTEXT_MAJOR_VERSION, attribute(stack, SDLVideo.SDL_GL_CONTEXT_MAJOR_VERSION),
            WGL_CONTEXT_MINOR_VERSION, attribute(stack, SDLVideo.SDL_GL_CONTEXT_MINOR_VERSION),
            WGL_CONTEXT_FLAGS, attribute(stack, SDLVideo.SDL_GL_CONTEXT_FLAGS),
            WGL_CONTEXT_PROFILE_MASK, attribute(stack, SDLVideo.SDL_GL_CONTEXT_PROFILE_MASK),
            if (noError) WGL_CONTEXT_OPENGL_NO_ERROR else 0, 1,
            0,
        )

    private fun attribute(stack: MemoryStack, name: Int): Int {
        val value = stack.callocInt(1)
        SDLVideo.SDL_GL_GetAttribute(name, value)
        return value.get(0)
    }

    private fun driverFunction(stack: MemoryStack, name: String): Long {
        val lookup = WinBase.GetProcAddress(null, driver, "DrvGetProcAddress")
        val function = if (lookup == 0L) 0L else JNI.callPP(MemoryUtil.memAddress(stack.ASCII(name)), lookup)
        if (function == 0L)
            LOGGER.warn("The driver does not expose {} without a context", name)
        return function
    }
}
//?}
