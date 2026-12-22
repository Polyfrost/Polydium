package org.polyfrost.polydium.client.perf

//? if >= 26.3 && < 26.4 {
/*import net.fabricmc.loader.api.FabricLoader
import org.lwjgl.sdl.SDLMessageBox
import org.lwjgl.sdl.SDL_MessageBoxButtonData
import org.lwjgl.sdl.SDL_MessageBoxData
import org.lwjgl.system.MemoryStack
import org.polyfrost.polydium.early.EarlyVulkan
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.io.IOException
import java.nio.IntBuffer
import java.nio.file.Files
import java.nio.file.Path

object IrisVulkanProtection {
    private val LOGGER = LoggerFactory.getLogger("polydium/vulkan")

    private const val BACKEND_KEY = "preferredGraphicsBackend:"

    private const val CRASHES_BEFORE_PROMPT = 2

    private var counted = false

    // Same file as Iris's own protection in newer versions, so the count carries over
    @JvmStatic private fun counter(): Path = FabricLoader.getInstance().gameDir.resolve("iris_vkcrash")

    @JvmStatic private fun crashes(): Int = if (Files.exists(counter())) parseCount(String(Files.readAllBytes(counter()))) else 0

    @JvmStatic fun parseCount(text: String): Int {
        try {
            return Math.max(0, Integer.parseInt(text.trim()))
        } catch (e: NumberFormatException) {
            return 0
        }
    }

    @JvmStatic fun withOpenGl(options: List<String>): List<String> {
        val lines = ArrayList<String>(options)
        lines.removeIf { line -> line.startsWith(BACKEND_KEY) }
        lines.add("$BACKEND_KEY\"opengl\"")
        return lines
    }

    @JvmStatic fun offerOpenGl() {
        try {
            if (crashes() < CRASHES_BEFORE_PROMPT)
                return
            val options = FabricLoader.getInstance().gameDir.resolve("options.txt")
            val lines = if (Files.exists(options)) Files.readAllLines(options) else listOf()
            if (lines.stream().noneMatch { line -> line.startsWith(BACKEND_KEY) && line.contains("opengl") } && openGlChosen()) {
                EarlyVulkan.playerPickedGraphicsApi()
                EarlyVulkan.setGraphicsApi("opengl")
                if (!lines.isEmpty())
                    Files.write(options, withOpenGl(lines))
            }
            clear()
        } catch (t: Throwable) {
            LOGGER.warn("Couldn't offer OpenGL after repeated Vulkan crashes", t)
        }
    }

    @JvmStatic private fun openGlChosen(): Boolean {
        val stack = MemoryStack.stackPush()
        try {
            val buttons = SDL_MessageBoxButtonData.calloc(2, stack)
            buttons.get(0).buttonID(0).text(stack.UTF8("Keep Vulkan")).flags(SDLMessageBox.SDL_MESSAGEBOX_BUTTON_ESCAPEKEY_DEFAULT)
            buttons.get(1).buttonID(1).text(stack.UTF8("Switch to OpenGL")).flags(SDLMessageBox.SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT)
            val box = SDL_MessageBoxData.calloc(stack)
                .flags(SDLMessageBox.SDL_MESSAGEBOX_ERROR)
                .title(stack.UTF8("Vulkan crashed!"))
                .message(stack.UTF8("Your GPU crashed more than once on Vulkan with Iris installed. Switch to OpenGL to try to fix this?"))
                .buttons(buttons)
            val pressed = stack.ints(0)
            if (!SDLMessageBox.SDL_ShowMessageBox(box, pressed))
                throw IllegalStateException("SDL could not show the message box")
            return pressed.get(0) == 1
        } finally {
        stack.close()
        }
    }

    // One lost device fails every later Vulkan call too
    @JvmStatic @Synchronized fun deviceLost() {
        if (counted)
            return
        counted = true
        try {
            Files.writeString(counter(), (crashes() + 1).toString())
        } catch (e: IOException) {
            LOGGER.warn("Couldn't record the Vulkan crash", e)
        }
    }

    @JvmStatic fun clear() {
        try {
            Files.deleteIfExists(counter())
        } catch (e: IOException) {
            LOGGER.warn("Couldn't reset the Vulkan crash count", e)
        }
    }
}
*///?}
