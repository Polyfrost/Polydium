package org.polyfrost.polydium.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
//? if >= 1.21.11 {
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.compat.Mods;
import org.polyfrost.polydium.early.EarlyVulkan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
//?}
//? if >= 1.21.11 && < 26.3
/*import org.polyfrost.polydium.vulkan.IrisVulkanGate;*/
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.PreferredGraphicsApi;
//?} else if >= 1.21.11 {
/*import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.polyfrost.polydium.vulkan.GraphicsApi;
import org.polyfrost.polydium.vulkan.VulkanActive;
*///?}

public final class VulkanPrompt {
    //? if >= 1.21.11
    private static final Identifier IMAGE = Identifier.fromNamespaceAndPath("polydium", "textures/gui/vulkan_prompt.png");

    @SuppressWarnings("UnusedVariable") // only read on some Minecraft versions
    private static boolean pending;
    //? if >= 1.21.11 {
    private static final String SHADER_MENU = "net.irisshaders.iris.gui.screen.ShaderPackScreen";
    private static final Set<String> POLYPLUS_MENUS = Set.of("org.polyfrost.polyplus.client.gui.PolyPlusLobbyScreen", "org.polyfrost.polyplus.client.gui.PolyPlusMainMenuScreen");
    // expected-backend after Vulkan was picked for shaders, so the next launch confirms the switch
    private static final String VULKAN_FOR_SHADERS = "vulkan-shaders";

    private static boolean shadersPending;
    private static boolean shadersOn;
    private static boolean pickedForShaders;
    private static boolean confirmShaders;
    private static @Nullable String backend;
    private static @Nullable String loadPreference;
    private static @Nullable String switchedTo;
    private static boolean changed;
    //?}
    //? if >= 1.21.11 && < 26.2
    /*private static boolean vulkanModNoticed;*/

    private VulkanPrompt() {
    }

    public static final class Notice extends AlertScreen {
        public static final int MAX_WIDTH = 320;

        @SuppressWarnings("UnusedMethod") // only called on some Minecraft versions
        private Notice(Runnable callback) {
            super(callback, Component.translatable("polydium.vulkanModNotice.title"), Component.translatable("polydium.vulkanModNotice"), CommonComponents.GUI_OK, true);
        }
    }

    public static void tick(Minecraft mc) {
        // Only versions with Polydium's Vulkan backport and published VulkanMod releases
        //? if >= 1.21.11 && < 26.2 {
        /*if (Mods.VULKANMOD) {
            if (!vulkanModNoticed && mc.player != null && mc.screen == null) {
                vulkanModNoticed = true;
                mc.setScreen(new Notice(() -> mc.setScreen(null)));
            }
            return;
        }
        *///?}
        //? if >= 1.21.11 {
        if (shadersPending && offerShaders(mc))
            return;
        if (switchedTo != null && mc.player != null && mc/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/ == null) {
            String key = "polydium.backendSwitch." + switchedTo;
            Identifier image = Identifier.fromNamespaceAndPath("polydium", "textures/gui/graphics_api_" + (switchedTo.equals("vulkan") ? "opengl" : "vulkan") + ".png");
            boolean wayBack = confirmShaders;
            String message = !wayBack || !EarlyVulkan.irisShadersOn() ? key : IrisShaders.packInUse() ? "polydium.shadersPrompt.switched" : "polydium.shadersPrompt.failed";
            switchedTo = null;
            recordBackend(backend);
            mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(new ConfirmScreen(ok -> mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(null),
                    Component.translatable(key + ".title"), Component.translatable(message), CommonComponents.GUI_OK, CommonComponents.GUI_OK) {
                @Override
                protected void addAdditionalText() {
                    this.layout.visitWidgets(widget -> {
                        if (widget instanceof MultiLineTextWidget text)
                            text.setMaxWidth(Math.min(this.width - 50, Notice.MAX_WIDTH));
                    });
                    if (!FabricLoader.getInstance().isModLoaded("sodium"))
                        return;
                    int height = Math.min(80, this.height / 3);
                    this.layout.addChild(ImageWidget.texture(height * 4, height, image, height * 4, height));
                }

                @Override
                protected void addButtons(LinearLayout buttons) {
                    buttons.addChild(Button.builder(CommonComponents.GUI_OK, button -> this.callback.accept(true)).width(150).build());
                    if (wayBack)
                        buttons.addChild(Button.builder(Component.translatable("polydium.shadersPrompt.back"), button -> {
                            pick(mc, false);
                            this.callback.accept(true);
                        }).width(150).build());
                }
            });
            return;
        }
        if (!pending || shadersPending || mc.player == null || mc/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/ != null)
            return;
        pending = false;
        boolean active = active();
        if (!active && !VulkanAvailability.available())
            return;
        writeMarker("vulkan-prompt");
        if (active)
            return;
        String key = /*? if >= 26.2 {*/"polydium.vulkanPrompt.message"/*?} else {*//*"polydium.vulkanPrompt.message.backport"*//*?}*/;
        mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(prompt(mc, null, "polydium.vulkanPrompt.title", key, false));
        //?}
    }

    //? if >= 1.21.11 {
    private static boolean active() {
        return /*? if >= 26.2 {*/"Vulkan".equalsIgnoreCase(RenderSystem.getDevice().getDeviceInfo().backendName())/*?} else {*//*VulkanActive.active*//*?}*/;
    }

    private static void pick(Minecraft mc, boolean vulkan) {
        //? if >= 26.2 {
        mc.options.preferredGraphicsBackend().set(vulkan ? PreferredGraphicsApi.VULKAN : PreferredGraphicsApi.OPENGL);
        mc.options.save();
        //?} else {
        /*GraphicsApi.OPTION.set(vulkan ? GraphicsApi.VULKAN : GraphicsApi.OPENGL);
        *///?}
    }

    private static Screen prompt(Minecraft mc, @Nullable Screen parent, String title, String message, boolean shaders) {
        return new ConfirmScreen(yes -> {
            if (yes) {
                pickedForShaders = shaders;
                pick(mc, true);
                // 26.4 doesn't report saved options
                if (shaders)
                    recordBackend(VULKAN_FOR_SHADERS);
            }
            mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(parent);
        }, Component.translatable(title), Component.translatable(message),
                Component.translatable("polydium.vulkanPrompt.yes"), Component.translatable("polydium.vulkanPrompt.no")) {
            @Override
            protected void addAdditionalText() {
                int height = Math.min(171, this.height / 3);
                int width = height * 502 / 342;
                this.layout.addChild(ImageWidget.texture(width, height, IMAGE, width, height));
                this.layout.addChild(new StringWidget(Component.translatable("polydium.vulkanPrompt.restart").withStyle(ChatFormatting.YELLOW), this.font));
            }
        };
    }

    private static boolean offerShaders(Minecraft mc) {
        Screen screen = mc/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/;
        if (screen == null || mc/*? if >= 26.2 {*/.gui.overlay()/*?} else {*//*.getOverlay()*//*?}*/ != null)
            return false;
        String name = screen.getClass().getName();
        boolean menu = screen instanceof TitleScreen || POLYPLUS_MENUS.contains(name);
        if (!name.equals(SHADER_MENU) && !(shadersOn && menu))
            return false;
        shadersPending = false;
        if (!canOfferShaders())
            return false;
        openShadersPrompt(mc, screen);
        return true;
    }

    public static boolean canOfferShaders() {
        // The marker is only written after a probe found Vulkan, so later launches don't have to probe again
        return shadersRunOnVulkan() && Boolean.TRUE.equals(EarlyVulkan.vulkanEligible()) && !EarlyVulkan.failed() && !active()
                && (VulkanAvailability.available() || VulkanAvailability.unavailableLine() == null && exists("vulkan-shaders-prompt"));
    }

    public static void openShadersPrompt(Minecraft mc, Screen parent) {
        pending = false;
        shadersPending = false;
        writeMarker("vulkan-prompt");
        writeMarker("vulkan-shaders-prompt");
        mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(prompt(mc, parent, "polydium.shadersPrompt.title", "polydium.shadersPrompt.message", true));
    }

    private static boolean shadersRunOnVulkan() {
        // Streamproof refuses to start on Vulkan
        if (!Mods.loaded("iris") || Mods.loaded("streamproof"))
            return false;
        //? if < 26.3 {
        /*if (!IrisVulkanGate.PORT)
            return false;
        *///?}
        //? if < 26.2 {
        /*if (Mods.VULKANMOD || PolydiumMixinPlugin.SODIUM_BLOCKS_VULKAN || PolydiumMixinPlugin.standsDown("VulkanBackendList") || PolydiumMixinPlugin.isDisabled("VulkanBackendList"))
            return false;
        *///?}
        return true;
    }

    public static void loadFinished(boolean vulkan, String preference) {
        if (backend != null)
            return;
        backend = vulkan ? "vulkan" : "opengl";
        loadPreference = preference;
        if (EarlyVulkan.openGlOnce)
            return;
        Path file = backendFile();
        String expected;
        try {
            expected = Files.exists(file) ? Files.readString(file).strip() : null;
        } catch (IOException e) {
            return;
        }
        String requested = requestedBackend(preference);
        String previous = expected != null && expected.startsWith("any:") ? expected.substring("any:".length()) : null;
        boolean unknown = expected == null || expected.equals("any") || previous != null;
        boolean switched = unknown
                ? (EarlyVulkan.backendChanged || (requested != null && !requested.equals(backend))) && !backend.equals(previous)
                : !expected.equals(backend);
        if (!switched)
            recordBackend(backend);
        else {
            switchedTo = backend;
            confirmShaders = vulkan && VULKAN_FOR_SHADERS.equals(expected);
            if (unknown)
                recordBackend(vulkan ? "opengl" : "vulkan");
        }
    }

    private static void recordBackend(String value) {
        Path file = backendFile();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, value);
        } catch (IOException ignored) {
            // best effort: an unreadable or missing file keeps the default behaviour
        }
    }

    public static void saved(String preference) {
        if (backend == null || (!changed && preference.equals(loadPreference)))
            return;
        changed = true;
        switchedTo = null;
        String requested = requestedBackend(preference);
        recordBackend("vulkan".equals(requested) && pickedForShaders ? VULKAN_FOR_SHADERS : requested != null ? requested : "any:" + backend);
    }

    private static @Nullable String requestedBackend(String preference) {
        String value = preference.toLowerCase(Locale.ROOT);
        //? if >= 26.4 {
        if (value.equals("default"))
            return "vulkan";
        //?} else if >= 26.2 {
        /*if (value.equals("default"))
            return "opengl";
        *///?}
        return value.equals("vulkan") || value.equals("opengl") ? value : null;
    }

    private static Path backendFile() {
        return FabricLoader.getInstance().getGameDir().resolve("polydium").resolve("expected-backend");
    }

    // Called from Minecraft.<init> before the window exists, the only point where probing Vulkan is safe
    public static void probeAtStartup(String preference) {
        //? if < 26.2
        /*if (Mods.VULKANMOD) return;*/
        if (!Boolean.TRUE.equals(EarlyVulkan.vulkanEligible()))
            return;
        boolean general = !EarlyVulkan.switched() && !exists("vulkan-prompt");
        boolean shaders = shadersRunOnVulkan() && !EarlyVulkan.failed() && !"vulkan".equals(requestedBackend(preference))
                && EarlyVulkan.irisPackPicked() && !exists("vulkan-shaders-prompt");
        if (!general && !shaders || exists("vulkan-probe"))
            return;
        // Java can't catch a native crash in the probe; the marker left behind keeps it from repeating every launch
        Path guard = writeMarker("vulkan-probe");
        if (guard == null)
            return;
        VulkanAvailability.probe();
        pending = general;
        shadersPending = shaders && VulkanAvailability.available();
        shadersOn = EarlyVulkan.irisShadersOn();
        try {
            Files.delete(guard);
        } catch (IOException ignored) {
            // best effort: an unreadable or missing file keeps the default behaviour
        }
    }

    private static boolean exists(String marker) {
        return markers(marker).stream().anyMatch(Files::exists);
    }

    private static @Nullable Path writeMarker(String name) {
        for (Path marker : markers(name)) {
            try {
                Files.createDirectories(marker.getParent());
                Files.writeString(marker, "");
                return marker;
            } catch (IOException ignored) {
                // best effort: an unreadable or missing file keeps the default behaviour
            }
        }
        return null;
    }

    private static List<Path> markers(String name) {
        Path local = FabricLoader.getInstance().getGameDir().resolve("polydium").resolve(name);
        try {
            String home = System.getProperty("user.home");
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            Path dir;
            if (os.startsWith("windows")) {
                String appData = System.getenv("APPDATA");
                dir = Path.of(appData != null ? appData : home, "Polydium");
            } else if (os.startsWith("mac")) {
                dir = Path.of(home, "Library", "Application Support", "Polydium");
            } else {
                String xdg = System.getenv("XDG_CONFIG_HOME");
                dir = (xdg != null && !xdg.isBlank() ? Path.of(xdg) : Path.of(home, ".config")).resolve("polydium");
            }
            return List.of(dir.resolve(name), local);
        } catch (RuntimeException e) {
            return List.of(local);
        }
    }
    //?}
}
