package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.Window
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.ModContainer
import net.fabricmc.loader.api.metadata.ModOrigin
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.language.I18n
import net.minecraft.locale.Language
import org.lwjgl.BufferUtils
import org.lwjgl.PointerBuffer
//? if >= 26.3 {
import org.lwjgl.sdl.SDL_realloc_func
import org.lwjgl.sdl.SDL_realloc_funcI
//?} else {
/*import org.lwjgl.glfw.GLFWAllocateCallback
import org.lwjgl.glfw.GLFWAllocateCallbackI
*///?}
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GLCapabilities
import org.lwjgl.system.FunctionProvider
import org.lwjgl.system.MemoryUtil
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged

import java.lang.StackWalker.StackFrame
import java.lang.reflect.Constructor
import java.net.URISyntaxException
import java.net.URL
import java.nio.file.FileSystemNotFoundException
import java.nio.file.Files
import java.nio.file.InvalidPathException
import java.nio.file.Path
import java.security.CodeSource
import java.util.AbstractSet
import java.util.Collections
import java.util.function.IntFunction

// Mods written for OpenGL call LWJGL's bindings directly, which aborts the JVM when no context is current. The render
// thread gets capabilities of its own instead. Where the translation layer in the gl package doesn't run, they are made of
// stubs: a few queries are answered from the Vulkan device and every other function returns 0.
object RawGl {
    private val LOGGER = LoggerFactory.getLogger("polydium/vulkan")
    private val WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
    private const val TOAST_TITLE = "polydium.rawGl.title"
    private const val UNKNOWN_MOD = "polydium.rawGl.unknownMod"

    // Minecraft's pipelines and render passes own this state on OpenGL too, so losing a mod's stray write changes nothing
    private val PIPELINE_STATE = setOf("glEnable", "glDisable", "glBlendFunc", "glBlendFuncSeparate", "glDepthFunc", "glDepthMask", "glColorMask", "glPolygonMode", "glPolygonOffset", "glScissor", "glViewport", "glFinish", "glFlush", "glGetError")

    // only the render thread has these capabilities, so none of this state is shared
    private val reported: MutableSet<String> = HashSet()
    private val toasted: MutableSet<String> = HashSet()
    private val pendingToasts: MutableList<String> = ArrayList()
    private val strings: MutableMap<Int, Long> = HashMap()
    private var calls = 0L

    private var vendor: String? = null
    private var renderer: String? = null
    private var version: String? = null
    private var maxTextureSize = 0

    @JvmStatic fun vendor(): String? = vendor

    /**
     * Called by functions the translation layer doesn't have.
     */
    @JvmStatic fun missing() {
        report(false)
    }

    /**
     * Gives the render thread OpenGL capabilities. With [supported], which lists versions and extensions, the bindings have
     * been redirected to the translation layer. Without it, functions do nothing.
     */
    @JvmStatic @JvmOverloads fun install(vendor: String, renderer: String, version: String, maxTextureSize: Int, supported: Set<String>? = null) {
        RawGl.vendor = vendor
        RawGl.renderer = renderer
        RawGl.version = version
        RawGl.maxTextureSize = maxTextureSize
        try {
            ClientTickEvents.END_CLIENT_TICK.register { _ -> showToasts() }
            val noop = stub { _, _ ->
                report(false)
                0L
            }
            val getString = stub { name, _ ->
                val string = string(name.toInt())
                report(string != 0L)
                string
            }
            val getIntegerv = stub { pname, data ->
                report(integers(pname.toInt(), data))
                0L
            }
            val functions: FunctionProvider = FunctionProvider { name -> when (MemoryUtil.memASCII(MemoryUtil.memAddress(name))) {
                "glGetString" -> getString
                "glGetIntegerv" -> getIntegerv
                else -> noop
            } }
            // LWJGL only resolves the functions of versions and extensions it is told are present
            val everything = object : AbstractSet<String>() {
                override fun contains(element: String): Boolean = true

                override fun iterator(): MutableIterator<String> = Collections.emptyIterator()

                override val size: Int get() {
                    return 0
                }
            }
            val constructor = GLCapabilities::class.java.getDeclaredConstructor(FunctionProvider::class.java, Set::class.java, Boolean::class.java, IntFunction::class.java)
            constructor.setAccessible(true)
            GL.setCapabilities(constructor.newInstance(functions, supported ?: everything, false, IntFunction(BufferUtils::createPointerBuffer)))
        } catch (t: Throwable) {
            LOGGER.warn("Mods that call OpenGL directly will crash the game on the Vulkan backend", t)
        }
    }

    // Any LWJGL callback taking two pointer-sized arguments and returning one works: its arguments are the first two of
    // whichever OpenGL function it stands in for, and the caller cleans up any others. The windowing library's allocator
    // callback is used because it's always on the classpath.
    //? if >= 26.3 {
    @JvmStatic private fun stub(function: SDL_realloc_funcI): Long = SDL_realloc_func.create(function).address()
    //?} else {
    /*@JvmStatic private fun stub(function: GLFWAllocateCallbackI): Long {
        return GLFWAllocateCallback.create(function).address()
    }
    *///?}

    @JvmStatic private fun string(name: Int): Long {
        val value = when (name) {
            GL11C.GL_VENDOR -> vendor
            GL11C.GL_RENDERER -> renderer
            GL11C.GL_VERSION -> version
            else -> null
        }
        // never freed, the same as a driver's strings
        return if (value == null) 0L else strings.computeIfAbsent(name) { _ -> MemoryUtil.memAddress(MemoryUtil.memASCII(value)) }
    }

    @JvmStatic private fun integers(pname: Int, data: Long): Boolean {
        when (pname) {
            GL11C.GL_MAX_TEXTURE_SIZE -> MemoryUtil.memPutInt(data, maxTextureSize)

            GL11C.GL_VIEWPORT, GL11C.GL_SCISSOR_BOX -> {
                val window = Minecraft.getInstance().window
                MemoryUtil.memPutInt(data, 0)
                MemoryUtil.memPutInt(data + 4, 0)
                MemoryUtil.memPutInt(data + 8, window.width)
                MemoryUtil.memPutInt(data + 12, window.height)
            }

            else -> {
                // glGetInteger reads back an uninitialized stack value, so an unanswered query must not leave it as is
                MemoryUtil.memPutInt(data, 0)
                return false
            }
        }
        return true
    }

    @JvmStatic private fun report(answered: Boolean) {
        val call = calls++
        // shortcut: only the first calls and then one in 1021 are traced to a mod, because walking the stack takes
        // microseconds; a mod with few calls among another's many can go unreported, trace every call if that matters.
        // 1021 is prime so the sample doesn't settle on one position in a sequence that repeats every frame.
        if (call >= 256 && call % 1021 != 0L)
            return

        try {
            val frames = WALKER.walk { stack -> stack.dropWhile { frame -> !frame.className.startsWith("org.lwjgl.opengl.") }.limit(16L).toList() }
            val caller = frames.stream()
                .filter { frame -> !frame.className.startsWith("org.lwjgl.") && !frame.className.startsWith("com.mojang.blaze3d.opengl.") }
                .findFirst().orElse(null)
            if (caller == null)
                return

            // LWJGL's pointer-taking variants are named after the function they share
            var function = frames[0].methodName
            if (function.startsWith("ngl"))
                function = function.substring(1)
            if (!reported.add("$function ${caller.className}"))
                return

            val name = name(caller)
            val logName = name ?: "Unknown code"
            val site = "${caller.className}.${caller.methodName}"
            if (answered || PIPELINE_STATE.contains(function)) {
                LOGGER.warn("{} called {} directly in {}; handled without OpenGL on the Vulkan backend", logName, function, site)
            } else {
                LOGGER.warn("{} called {} directly in {}; it does nothing on the Vulkan backend, so the mod may render incorrectly", logName, function, site)
                val toast = name ?: UNKNOWN_MOD
                if (toasted.add(toast))
                    pendingToasts.add(toast)
            }
        } catch (t: Throwable) {
            // must not unwind into the native caller
            LOGGER.error("Failed to report a raw OpenGL call", t)
        }
    }

    @JvmStatic private fun name(caller: StackFrame): String? {
        var owner = caller.className
        var merged = false
        try {
            // a mixin's code runs from the class it was merged into
            val mixin = caller.declaringClass.getDeclaredMethod(caller.methodName, *caller.methodType.parameterArray()).getAnnotation(MixinMerged::class.java)
            if (mixin != null) {
                owner = mixin.mixin
                merged = true
            }
        } catch (ignored: ReflectiveOperationException) {
            // the other mod changed shape; leave its integration off
        } catch (ignored: LinkageError) {
            // the other mod changed shape; leave its integration off
        }

        val source = if (merged) null else codeSource(caller.declaringClass)
        var mod: ModContainer? = if (source == null) null else modAt(source)
        if (mod == null)
            mod = modWith("${owner.replace('.', '/')}.class")
        if (mod != null)
            return mod.metadata.name
        if (source != null && Files.isRegularFile(source))
            return source.fileName.toString()
        return null
    }

    @JvmStatic private fun codeSource(type: Class<*>): Path? {
        try {
            val source = type.protectionDomain.codeSource
            val location = if (source == null) null else source.location
            return if (location == null) null else Path.of(location.toURI()).toAbsolutePath().normalize()
        } catch (ignored: URISyntaxException) {
            return null
        } catch (ignored: IllegalArgumentException) {
            return null
        } catch (ignored: FileSystemNotFoundException) {
            return null
        } catch (ignored: SecurityException) {
            return null
        }
    }

    @JvmStatic private fun modAt(source: Path): ModContainer? {
        for (mod in FabricLoader.getInstance().allMods) {
            val origin = mod.origin
            if (origin.kind != ModOrigin.Kind.PATH)
                continue
            for (path in origin.paths) {
                if (path.toAbsolutePath().normalize().equals(source))
                    return mod
            }
        }
        return null
    }

    @JvmStatic private fun modWith(classFile: String): ModContainer? {
        for (mod in FabricLoader.getInstance().allMods) {
            try {
                if (mod.findPath(classFile).isPresent)
                    return mod
            } catch (ignored: InvalidPathException) {
                // not a usable path, so there is nothing to check
            }
        }
        return null
    }

    @JvmStatic private fun showToasts() {
        // the first calls can come before translations have loaded
        if (pendingToasts.isEmpty() || !Language.getInstance().has(TOAST_TITLE))
            return
        for (mod in pendingToasts)
            Notifications.info(I18n.get(TOAST_TITLE, if (mod == UNKNOWN_MOD) I18n.get(UNKNOWN_MOD) else mod), I18n.get("polydium.rawGl.message"), 10_000L)
        pendingToasts.clear()
    }
}
//?}
