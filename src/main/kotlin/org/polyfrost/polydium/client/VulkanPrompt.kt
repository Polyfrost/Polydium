package org.polyfrost.polydium.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.AlertScreen
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
//? if >= 1.21.11 {
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.ImageWidget
import net.minecraft.client.gui.components.MultiLineTextWidget
import net.minecraft.client.gui.components.StringWidget
import net.minecraft.client.gui.layouts.LinearLayout
import net.minecraft.client.gui.screens.ConfirmScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.resources.Identifier
import org.polyfrost.polydium.client.perf.IrisShaders
import org.polyfrost.polydium.compat.Mods
import org.polyfrost.polydium.early.EarlyVulkan

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
//?}
//? if >= 1.21.11 && < 26.3
/*import org.polyfrost.polydium.vulkan.IrisVulkanGate*/
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.PreferredGraphicsApi
//?} else if >= 1.21.11 {
/*import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
import org.polyfrost.polydium.vulkan.GraphicsApi
import org.polyfrost.polydium.vulkan.VulkanActive
*///?}

object VulkanPrompt {
    //? if >= 1.21.11
    @JvmField internal val IMAGE = Identifier.fromNamespaceAndPath("polydium", "textures/gui/vulkan_prompt.png")

    private var pending = false

    //? if >= 1.21.11 {
    private const val SHADER_MENU = "net.irisshaders.iris.gui.screen.ShaderPackScreen"
    private val POLYPLUS_MENUS = setOf("org.polyfrost.polyplus.client.gui.PolyPlusLobbyScreen", "org.polyfrost.polyplus.client.gui.PolyPlusMainMenuScreen")

    // expected-backend after Vulkan was picked for shaders, so the next launch confirms the switch
    private const val VULKAN_FOR_SHADERS = "vulkan-shaders"

    private var shadersPending = false
    private var shadersOn = false
    private var pickedForShaders = false
    private var confirmShaders = false
    private var backend: String? = null
    private var loadPreference: String? = null
    private var switchedTo: String? = null
    private var changed = false
    //?}
    //? if >= 1.21.11 && < 26.2
    /*private var vulkanModNoticed = false*/

    class Notice(callback: Runnable) : AlertScreen(callback, Component.translatable("polydium.vulkanModNotice.title"), Component.translatable("polydium.vulkanModNotice"), CommonComponents.GUI_OK, true) {
        companion object {
            const val MAX_WIDTH = 320
        }
    }

    @JvmStatic fun tick(mc: Minecraft) {
        // Only versions with Polydium's Vulkan backport and published VulkanMod releases
        //? if >= 1.21.11 && < 26.2 {
        /*if (Mods.VULKANMOD) {
            if (!vulkanModNoticed && mc.player != null && mc.screen == null) {
                vulkanModNoticed = true
                mc.setScreen(Notice({ mc.setScreen(null) }))
            }
            return
        }
        *///?}
        //? if >= 1.21.11 {
        if (shadersPending && offerShaders(mc))
            return
        if (switchedTo != null && mc.player != null && mc/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/ == null) {
            val key = "polydium.backendSwitch.$switchedTo"
            val image = Identifier.fromNamespaceAndPath("polydium", "textures/gui/graphics_api_${if (switchedTo == "vulkan") "opengl" else "vulkan"}.png")
            val wayBack = confirmShaders
            val message = if (!wayBack || !EarlyVulkan.irisShadersOn()) key else if (IrisShaders.packInUse()) "polydium.shadersPrompt.switched" else "polydium.shadersPrompt.failed"
            switchedTo = null
            recordBackend(backend)
            mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(object : ConfirmScreen({ _ -> mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(null) }, Component.translatable("$key.title"), Component.translatable(message), CommonComponents.GUI_OK, CommonComponents.GUI_OK) {
                override fun addAdditionalText() {
                    this.layout.visitWidgets { widget ->
                        if (widget is MultiLineTextWidget)
                            widget.setMaxWidth(Math.min(this.width - 50, Notice.MAX_WIDTH))
                    }
                    if (!FabricLoader.getInstance().isModLoaded("sodium"))
                        return
                    val height = Math.min(80, this.height / 3)
                    this.layout.addChild(ImageWidget.texture(height * 4, height, image, height * 4, height))
                }

                override fun addButtons(buttons: LinearLayout) {
                    buttons.addChild(Button.builder(CommonComponents.GUI_OK) { _ -> this.callback.accept(true) }.width(150).build())
                    if (wayBack)
                        buttons.addChild(Button.builder(Component.translatable("polydium.shadersPrompt.back")) { _ ->
                            pick(mc, false)
                            this.callback.accept(true)
                        }.width(150).build())
                }
            })
            return
        }
        if (!pending || shadersPending || mc.player == null || mc/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/ != null)
            return
        pending = false
        val active = active()
        if (!active && !VulkanAvailability.available())
            return
        writeMarker("vulkan-prompt")
        if (active)
            return
        val key = /*? if >= 26.2 {*/"polydium.vulkanPrompt.message"/*?} else {*//*"polydium.vulkanPrompt.message.backport"*//*?}*/
        mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(prompt(mc, null, "polydium.vulkanPrompt.title", key, false))
        //?}
    }

    //? if >= 1.21.11 {
    @JvmStatic private fun active(): Boolean {
        return /*? if >= 26.2 {*/"Vulkan".equals(RenderSystem.getDevice().deviceInfo.backendName(), ignoreCase = true)/*?} else {*//*VulkanActive.active*//*?}*/
    }

    @JvmStatic internal fun pick(mc: Minecraft, vulkan: Boolean) {
        //? if >= 26.2 {
        mc.options.preferredGraphicsBackend().set(if (vulkan) PreferredGraphicsApi.VULKAN else PreferredGraphicsApi.OPENGL)
        mc.options.save()
        //?} else {
        /*GraphicsApi.OPTION.set(if (vulkan) GraphicsApi.VULKAN else GraphicsApi.OPENGL)
        *///?}
    }

    @JvmStatic private fun prompt(mc: Minecraft, parent: Screen?, title: String, message: String, shaders: Boolean): Screen {
        return object : ConfirmScreen({ yes ->
            if (yes) {
                pickedForShaders = shaders
                pick(mc, true)
                // 26.4 doesn't report saved options
                if (shaders)
                    recordBackend(VULKAN_FOR_SHADERS)
            }
            mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(parent)
        }, Component.translatable(title), Component.translatable(message), Component.translatable("polydium.vulkanPrompt.yes"), Component.translatable("polydium.vulkanPrompt.no")) {
            override fun addAdditionalText() {
                val height = Math.min(171, this.height / 3)
                val width = height * 502 / 342
                this.layout.addChild(ImageWidget.texture(width, height, IMAGE, width, height))
                this.layout.addChild(StringWidget(Component.translatable("polydium.vulkanPrompt.restart").withStyle(ChatFormatting.YELLOW), this.font))
            }
        }
    }

    @JvmStatic private fun offerShaders(mc: Minecraft): Boolean {
        val screen = mc/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/
        if (screen == null || mc/*? if >= 26.2 {*/.gui.overlay()/*?} else {*//*.getOverlay()*//*?}*/ != null)
            return false
        val name = screen.javaClass.name
        val menu = screen is TitleScreen || POLYPLUS_MENUS.contains(name)
        if (name != SHADER_MENU && !(shadersOn && menu))
            return false
        shadersPending = false
        if (!canOfferShaders())
            return false
        openShadersPrompt(mc, screen)
        return true
    }

    @JvmStatic fun canOfferShaders(): Boolean {
        // The marker is only written after a probe found Vulkan, so later launches don't have to probe again
        return shadersRunOnVulkan() && java.lang.Boolean.TRUE == EarlyVulkan.vulkanEligible() && !EarlyVulkan.failed() && !active()
            && (VulkanAvailability.available() || VulkanAvailability.unavailableLine() == null && exists("vulkan-shaders-prompt"))
    }

    @JvmStatic fun openShadersPrompt(mc: Minecraft, parent: Screen) {
        pending = false
        shadersPending = false
        writeMarker("vulkan-prompt")
        writeMarker("vulkan-shaders-prompt")
        mc/*? if >= 26.2 {*/.gui/*?}*/.setScreen(prompt(mc, parent, "polydium.shadersPrompt.title", "polydium.shadersPrompt.message", true))
    }

    @JvmStatic private fun shadersRunOnVulkan(): Boolean {
        // Streamproof refuses to start on Vulkan
        if (!Mods.loaded("iris") || Mods.loaded("streamproof"))
            return false
        //? if < 26.3 {
        /*if (!IrisVulkanGate.PORT)
            return false
        *///?}
        return !backportBlocked()
    }

    @Suppress("FunctionOnlyReturningConstant") // depends on the installed mods on older versions
    @JvmStatic private fun backportBlocked(): Boolean {
        //? if < 26.2 {
        /*return Mods.VULKANMOD || PolydiumMixinPlugin.SODIUM_BLOCKS_VULKAN || PolydiumMixinPlugin.standsDown("VulkanBackendList") || PolydiumMixinPlugin.isDisabled("VulkanBackendList")
        *///?} else
        return false
    }

    @JvmStatic fun loadFinished(vulkan: Boolean, preference: String) {
        if (backend != null)
            return
        backend = if (vulkan) "vulkan" else "opengl"
        loadPreference = preference
        if (EarlyVulkan.openGlOnce)
            return
        val file = backendFile()
        val expected: String?
        try {
            expected = if (Files.exists(file)) Files.readString(file).trim() else null
        } catch (ignored: IOException) {
            return
        }
        val requested = requestedBackend(preference)
        val previous = if (expected != null && expected.startsWith("any:")) expected.substring("any:".length) else null
        val unknown = expected == null || expected == "any" || previous != null
        val switched = if (unknown)
            (EarlyVulkan.backendChanged || (requested != null && requested != backend)) && backend != previous
        else expected != backend
        if (!switched)
            recordBackend(backend)
        else {
            switchedTo = backend
            confirmShaders = vulkan && VULKAN_FOR_SHADERS == expected
            if (unknown)
                recordBackend(if (vulkan) "opengl" else "vulkan")
        }
    }

    @JvmStatic private fun recordBackend(value: String?) {
        val file = backendFile()
        try {
            Files.createDirectories(file.parent)
            Files.writeString(file, value)
        } catch (ignored: IOException) {
            // best effort: an unreadable or missing file keeps the default behaviour
        }
    }

    @JvmStatic fun saved(preference: String) {
        if (backend == null || (!changed && preference == loadPreference))
            return
        changed = true
        switchedTo = null
        val requested = requestedBackend(preference)
        recordBackend(if ("vulkan" == requested && pickedForShaders) VULKAN_FOR_SHADERS else if (requested != null) requested else "any:$backend")
    }

    @JvmStatic private fun requestedBackend(preference: String): String? {
        val value = preference.lowercase(Locale.ROOT)
        //? if >= 26.4 {
        if (value == "default")
            return "vulkan"
        //?} else if >= 26.2 {
        /*if (value == "default")
            return "opengl"
        *///?}
        return if (value == "vulkan" || value == "opengl") value else null
    }

    @JvmStatic private fun backendFile(): Path = FabricLoader.getInstance().gameDir.resolve("polydium").resolve("expected-backend")

    // Called from Minecraft.<init> before the window exists, the only point where probing Vulkan is safe
    @JvmStatic fun probeAtStartup(preference: String) {
        //? if < 26.2
        /*if (Mods.VULKANMOD) return*/
        if (java.lang.Boolean.TRUE != EarlyVulkan.vulkanEligible())
            return
        val general = !EarlyVulkan.switched() && !exists("vulkan-prompt")
        val shaders = shadersRunOnVulkan() && !EarlyVulkan.failed() && "vulkan" != requestedBackend(preference)
            && EarlyVulkan.irisPackPicked() && !exists("vulkan-shaders-prompt")
        val integrated = "opengl".equals(preference, ignoreCase = true) && !Mods.loaded("streamproof") && !backportBlocked() && EarlyVulkan.integratedLanding()
        if (!general && !shaders && !integrated || exists("vulkan-probe"))
            return
        // Java can't catch a native crash in the probe; the marker left behind keeps it from repeating every launch
        val guard = writeMarker("vulkan-probe")
        if (guard == null)
            return
        VulkanAvailability.probe()
        if (integrated)
            EarlyVulkan.retryIntegratedLanding(VulkanAvailability.discreteGpuAvailable())
        pending = general
        shadersPending = shaders && VulkanAvailability.available()
        shadersOn = EarlyVulkan.irisShadersOn()
        try {
            Files.delete(guard)
        } catch (ignored: IOException) {
            // best effort: an unreadable or missing file keeps the default behaviour
        }
    }

    @JvmStatic private fun exists(marker: String): Boolean = markers(marker).stream().anyMatch(Files::exists)

    @JvmStatic private fun writeMarker(name: String): Path? {
        for (marker in markers(name)) {
            try {
                Files.createDirectories(marker.parent)
                Files.writeString(marker, "")
                return marker
            } catch (ignored: IOException) {
                // best effort: an unreadable or missing file keeps the default behaviour
            }
        }
        return null
    }

    @JvmStatic private fun markers(name: String): List<Path> {
        val local = FabricLoader.getInstance().gameDir.resolve("polydium").resolve(name)
        try {
            val home = System.getProperty("user.home")
            val os = System.getProperty("os.name", "").lowercase(Locale.ROOT)
            val dir: Path
            if (os.startsWith("windows")) {
                val appData = System.getenv("APPDATA")
                dir = Path.of(if (appData != null) appData else home, "Polydium")
            } else if (os.startsWith("mac")) {
                dir = Path.of(home, "Library", "Application Support", "Polydium")
            } else {
                val xdg = System.getenv("XDG_CONFIG_HOME")
                dir = (if (xdg != null && !xdg.isBlank()) Path.of(xdg) else Path.of(home, ".config")).resolve("polydium")
            }
            return listOf(dir.resolve(name), local)
        } catch (ignored: RuntimeException) {
            return listOf(local)
        }
    }
    //?}
}
