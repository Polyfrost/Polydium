package org.polyfrost.polydium.client.fix;

//? if >= 26.3 {
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.Kernel32Util;
import com.sun.jna.platform.win32.Tlhelp32.MODULEENTRY32W;
import com.sun.jna.platform.win32.VerRsrc.VS_FIXEDFILEINFO;
import com.sun.jna.platform.win32.VersionUtil;
import com.sun.jna.platform.win32.Win32Exception;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.GDI32;
import org.lwjgl.system.windows.PIXELFORMATDESCRIPTOR;
import org.lwjgl.system.windows.WinBase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.IntBuffer;
import java.util.List;
import java.util.regex.Pattern;

public final class AmdGlWindow {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/amd-gl-window");
    private static final String AMD_DRIVER = "atio6axx.dll";
    private static final Pattern ANY_DRIVER = Pattern.compile("(?i)(atio6axx|nvoglv64|ig\\w*icd64)\\.dll");

    private static final int WGL_DRAW_TO_WINDOW = 0x2001;
    private static final int WGL_ACCELERATION = 0x2003;
    private static final int WGL_DOUBLE_BUFFER = 0x2011;
    private static final int WGL_RED_BITS = 0x2015;
    private static final int WGL_GREEN_BITS = 0x2017;
    private static final int WGL_BLUE_BITS = 0x2019;
    private static final int WGL_ALPHA_BITS = 0x201B;
    private static final int WGL_DEPTH_BITS = 0x2022;
    private static final int WGL_FULL_ACCELERATION = 0x2027;
    private static final int WGL_FRAMEBUFFER_SRGB_CAPABLE = 0x20A9;

    private static final int WGL_CONTEXT_MAJOR_VERSION = 0x2091;
    private static final int WGL_CONTEXT_MINOR_VERSION = 0x2092;
    private static final int WGL_CONTEXT_FLAGS = 0x2094;
    private static final int WGL_CONTEXT_PROFILE_MASK = 0x9126;
    private static final int WGL_CONTEXT_OPENGL_NO_ERROR = 0x31B3;

    private static final long DRIVER = findHangingDriver();
    private static int pixelFormat;

    private AmdGlWindow() {
    }

    private static long findHangingDriver() {
        if (Platform.get() != Platform.WINDOWS || Boolean.getBoolean("polydium.noAmdGlWindow"))
            return 0L;
        long driver = WinBase.GetModuleHandle(null, AMD_DRIVER);
        if (driver == 0L)
            return 0L;
        try {
            List<MODULEENTRY32W> drivers = loadedModules().stream()
                    .filter(module -> ANY_DRIVER.matcher(module.szModule()).matches()).toList();
            if (drivers.size() != 1)
                return 0L;
            VS_FIXEDFILEINFO version = VersionUtil.getFileVersionInfo(drivers.getFirst().szExePath());
            LOGGER.info("AMD OpenGL driver {}.{}.{}.{}", version.getFileVersionMajor(), version.getFileVersionMinor(),
                    version.getFileVersionRevision(), version.getFileVersionBuild());
            boolean hangs = version.getFileVersionMajor() == 32 && version.getFileVersionMinor() == 0 && version.getFileVersionRevision() == 32029;
            return hangs ? driver : 0L;
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not read the AMD OpenGL driver version", e);
            return 0L;
        }
    }

    private static List<MODULEENTRY32W> loadedModules() {
        int process = Kernel32.INSTANCE.GetCurrentProcessId();
        try {
            return Kernel32Util.getModules(process);
        } catch (Win32Exception e) {
            return Kernel32Util.getModules(process);
        }
    }

    public static long createWindow(CharSequence title, int width, int height, long flags) {
        if (DRIVER == 0L)
            return 0L;
        long window = 0L;
        try {
            window = createWithCopiedFormat(title, width, height, flags);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not create the window without a temporary OpenGL context", e);
        }
        if (window == 0L)
            LOGGER.warn("Letting SDL create the window: {}", SDLError.SDL_GetError());
        else
            LOGGER.info("Created window \"{}\" without a temporary OpenGL context, pixel format {}", title, pixelFormat);
        return window;
    }

    public static long createContext(long window) {
        if (DRIVER == 0L)
            return 0L;
        long context = 0L;
        try {
            context = createDirectly(window);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not create the OpenGL context without a temporary one", e);
        }
        if (context == 0L)
            LOGGER.warn("Letting SDL create the OpenGL context");
        else
            LOGGER.info("Created the OpenGL context without a temporary one");
        return context;
    }

    private static long createWithCopiedFormat(CharSequence title, int width, int height, long flags) {
        long donor = SDLVideo.SDL_CreateWindow("", 10, 10,
                SDLVideo.SDL_WINDOW_HIDDEN | SDLVideo.SDL_WINDOW_UTILITY | SDLVideo.SDL_WINDOW_NOT_FOCUSABLE);
        if (donor == 0L)
            return 0L;
        int properties = 0;
        try {
            if (!setPixelFormat(windowPointer(donor, SDLVideo.SDL_PROP_WINDOW_WIN32_HDC_POINTER)))
                return 0L;
            properties = SDLProperties.SDL_CreateProperties();
            if (properties == 0)
                return 0L;
            if (title != null && !title.isEmpty())
                SDLProperties.SDL_SetStringProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_TITLE_STRING, title);
            SDLProperties.SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_WIDTH_NUMBER, width);
            SDLProperties.SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_HEIGHT_NUMBER, height);
            SDLProperties.SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_FLAGS_NUMBER, flags);
            if (!SDLProperties.SDL_SetPointerProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_WIN32_PIXEL_FORMAT_HWND_POINTER,
                    windowPointer(donor, SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER)))
                return 0L;
            return SDLVideo.SDL_CreateWindowWithProperties(properties);
        } finally {
            if (properties != 0)
                SDLProperties.SDL_DestroyProperties(properties);
            SDLVideo.SDL_DestroyWindow(donor);
        }
    }

    private static long windowPointer(long window, String name) {
        long pointer = SDLProperties.SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(window), name, 0L);
        if (pointer == 0L)
            throw new IllegalStateException("SDL window has no " + name);
        return pointer;
    }

    private static boolean setPixelFormat(long hdc) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            if (pixelFormat == 0)
                pixelFormat = choosePixelFormat(stack, hdc);
            PIXELFORMATDESCRIPTOR descriptor = PIXELFORMATDESCRIPTOR.calloc(stack).nSize((short) PIXELFORMATDESCRIPTOR.SIZEOF);
            return pixelFormat != 0 && GDI32.DescribePixelFormat(null, hdc, pixelFormat, descriptor) != 0
                    && GDI32.SetPixelFormat(null, hdc, pixelFormat, descriptor);
        }
    }

    private static int choosePixelFormat(MemoryStack stack, long hdc) {
        long choose = driverFunction(stack, "wglChoosePixelFormatARB");
        if (choose == 0L)
            return 0;
        int[] attributes = {
                WGL_DRAW_TO_WINDOW, 1,
                WGL_RED_BITS, 8,
                WGL_GREEN_BITS, 8,
                WGL_BLUE_BITS, 8,
                WGL_ALPHA_BITS, 8,
                WGL_DOUBLE_BUFFER, 1,
                WGL_DEPTH_BITS, 16,
                WGL_ACCELERATION, WGL_FULL_ACCELERATION,
                attribute(stack, SDLVideo.SDL_GL_FRAMEBUFFER_SRGB_CAPABLE) != 0 ? WGL_FRAMEBUFFER_SRGB_CAPABLE : 0, 1,
                0
        };
        int[] format = new int[1];
        int[] count = new int[1];
        boolean chosen = JNI.callPPPPPI(hdc, attributes, new float[1], 1, format, count, choose) != 0 && count[0] > 0;
        return chosen ? format[0] : 0;
    }

    private static long createDirectly(long window) {
        long hdc = windowPointer(window, SDLVideo.SDL_PROP_WINDOW_WIN32_HDC_POINTER);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long create = driverFunction(stack, "wglCreateContextAttribsARB");
            if (create == 0L)
                return 0L;
            boolean share = attribute(stack, SDLVideo.SDL_GL_SHARE_WITH_CURRENT_CONTEXT) != 0;
            long sharedContext = share ? SDLVideo.SDL_GL_GetCurrentContext() : 0L;
            boolean noError = attribute(stack, SDLVideo.SDL_GL_CONTEXT_NO_ERROR) != 0;
            long context = JNI.callPPPP(hdc, sharedContext, contextAttributes(stack, noError), create);
            if (context == 0L && noError)
                context = JNI.callPPPP(hdc, sharedContext, contextAttributes(stack, false), create);
            if (context == 0L || !SDLVideo.SDL_GL_MakeCurrent(window, context))
                return 0L;
            return context;
        }
    }

    private static int[] contextAttributes(MemoryStack stack, boolean noError) {
        return new int[]{
                WGL_CONTEXT_MAJOR_VERSION, attribute(stack, SDLVideo.SDL_GL_CONTEXT_MAJOR_VERSION),
                WGL_CONTEXT_MINOR_VERSION, attribute(stack, SDLVideo.SDL_GL_CONTEXT_MINOR_VERSION),
                WGL_CONTEXT_FLAGS, attribute(stack, SDLVideo.SDL_GL_CONTEXT_FLAGS),
                WGL_CONTEXT_PROFILE_MASK, attribute(stack, SDLVideo.SDL_GL_CONTEXT_PROFILE_MASK),
                noError ? WGL_CONTEXT_OPENGL_NO_ERROR : 0, 1,
                0
        };
    }

    private static int attribute(MemoryStack stack, int name) {
        IntBuffer value = stack.callocInt(1);
        SDLVideo.SDL_GL_GetAttribute(name, value);
        return value.get(0);
    }

    private static long driverFunction(MemoryStack stack, String name) {
        long lookup = WinBase.GetProcAddress(null, DRIVER, "DrvGetProcAddress");
        long function = lookup == 0L ? 0L : JNI.callPP(MemoryUtil.memAddress(stack.ASCII(name)), lookup);
        if (function == 0L)
            LOGGER.warn("The driver does not expose {} without a context", name);
        return function;
    }
}
//?}
