package org.polyfrost.polydium.client.perf;

//? if >= 26.3 && < 26.4 {
/*import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.sdl.SDLMessageBox;
import org.lwjgl.sdl.SDL_MessageBoxButtonData;
import org.lwjgl.sdl.SDL_MessageBoxData;
import org.lwjgl.system.MemoryStack;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class IrisVulkanProtection {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/vulkan");

    private static final String BACKEND_KEY = "preferredGraphicsBackend:";

    private static final int CRASHES_BEFORE_PROMPT = 2;

    private static boolean counted;

    private IrisVulkanProtection() {
    }

    // Same file as Iris's own protection in newer versions, so the count carries over
    private static Path counter() {
        return FabricLoader.getInstance().getGameDir().resolve("iris_vkcrash");
    }

    private static int crashes() throws IOException {
        return Files.exists(counter()) ? parseCount(new String(Files.readAllBytes(counter()))) : 0;
    }

    public static int parseCount(String text) {
        try {
            return Math.max(0, Integer.parseInt(text.strip()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static List<String> withOpenGl(List<String> options) {
        List<String> lines = new ArrayList<>(options);
        lines.removeIf(line -> line.startsWith(BACKEND_KEY));
        lines.add(BACKEND_KEY + "\"opengl\"");
        return lines;
    }

    public static void offerOpenGl() {
        try {
            if (crashes() < CRASHES_BEFORE_PROMPT)
                return;
            Path options = FabricLoader.getInstance().getGameDir().resolve("options.txt");
            List<String> lines = Files.exists(options) ? Files.readAllLines(options) : List.of();
            if (lines.stream().noneMatch(line -> line.startsWith(BACKEND_KEY) && line.contains("opengl")) && openGlChosen()) {
                EarlyVulkan.playerPickedGraphicsApi();
                EarlyVulkan.setGraphicsApi("opengl");
                if (!lines.isEmpty())
                    Files.write(options, withOpenGl(lines));
            }
            clear();
        } catch (Throwable t) {
            LOGGER.warn("Couldn't offer OpenGL after repeated Vulkan crashes", t);
        }
    }

    private static boolean openGlChosen() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            SDL_MessageBoxButtonData.Buffer buttons = SDL_MessageBoxButtonData.calloc(2, stack);
            buttons.get(0).buttonID(0).text(stack.UTF8("Keep Vulkan")).flags(SDLMessageBox.SDL_MESSAGEBOX_BUTTON_ESCAPEKEY_DEFAULT);
            buttons.get(1).buttonID(1).text(stack.UTF8("Switch to OpenGL")).flags(SDLMessageBox.SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT);
            SDL_MessageBoxData box = SDL_MessageBoxData.calloc(stack)
                .flags(SDLMessageBox.SDL_MESSAGEBOX_ERROR)
                .title(stack.UTF8("Vulkan crashed!"))
                .message(stack.UTF8("Your GPU crashed more than once on Vulkan with Iris installed. Switch to OpenGL to try to fix this?"))
                .buttons(buttons);
            IntBuffer pressed = stack.ints(0);
            if (!SDLMessageBox.SDL_ShowMessageBox(box, pressed))
                throw new IllegalStateException("SDL could not show the message box");
            return pressed.get(0) == 1;
        }
    }

    // One lost device fails every later Vulkan call too
    public static synchronized void deviceLost() {
        if (counted)
            return;
        counted = true;
        try {
            Files.writeString(counter(), String.valueOf(crashes() + 1));
        } catch (IOException e) {
            LOGGER.warn("Couldn't record the Vulkan crash", e);
        }
    }

    public static void clear() {
        try {
            Files.deleteIfExists(counter());
        } catch (IOException e) {
            LOGGER.warn("Couldn't reset the Vulkan crash count", e);
        }
    }
}
*///?}
