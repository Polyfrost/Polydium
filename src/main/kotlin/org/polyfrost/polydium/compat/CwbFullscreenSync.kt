package org.polyfrost.polydium.compat

import org.polyfrost.polydium.client.minecraftOrNull
import com.mojang.blaze3d.platform.Window
import com.mojang.logging.LogUtils
import net.minecraft.client.Minecraft
import org.slf4j.Logger

import java.io.IOException
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

object CwbFullscreenSync {
    const val EXCLUSIVE_KEY = "exclusiveFullscreen:"
    const val SYNCED_KEY = "polydiumCwbSync:"
    private val LOGGER = LogUtils.getLogger()

    private var broken = false
    private var access: Access? = null
    private var startupExclusive: Boolean? = null
    private var pendingFullscreen: Boolean? = null

    @Suppress("UNCHECKED_CAST") // the enum class is only known at runtime through reflection
    private class Access {
        private val modeClass = Class.forName("dev.kirant.cwb.FullscreenMode") as Class<out Enum<*>>
        private val configClass = Class.forName("dev.kirant.cwb.CWBConfig")
        val config: Any = Class.forName("dev.kirant.cwb.CWB").getField("CONFIG").get(null)
        val getMode: Method = configClass.getMethod("getFullscreenMode")
        val setMode: Method = configClass.getMethod("setFullscreenMode", modeClass)
        val getPreferred: Method = configClass.getMethod("getPreferredFullscreenMode")
        val setPreferred: Method = configClass.getMethod("setPreferredFullscreenMode", modeClass)
        val windowPreferred: Field = Window::class.java.getDeclaredField("preferredFullscreenMode").also { it.isAccessible = true }
        val configFile: Field = configClass.getDeclaredField("filePath").also { it.isAccessible = true }
        val off = mode("OFF")
        val exclusive = mode("EXCLUSIVE")
        val borderless = mode("BORDERLESS")

        private fun mode(name: String): Any = modeClass.enumConstants.first { it.name == name }
    }

    private fun access(): Access? {
        access?.let { return it }
        if (broken) return null
        return try {
            Access().also { access = it }
        } catch (t: Throwable) {
            fail(t)
            null
        }
    }

    private fun fail(t: Throwable) {
        broken = true
        access = null
        LOGGER.warn("Polydium could not sync fullscreen settings with Cubes Without Borders", t)
    }

    @JvmStatic fun applyOptions(optionsFile: Path, fullscreen: Boolean) {
        val access = access() ?: return
        try {
            var preferred: Any? = access.getPreferred.invoke(access.config)
            val optionsExclusive = readExclusive(access, optionsFile)
            if (optionsExclusive != null) {
                if (optionsExclusive) preferred = access.exclusive
                else if (preferred === access.exclusive) preferred = access.borderless
                access.setPreferred.invoke(access.config, preferred)
            }
            startupExclusive = preferred === access.exclusive
            if (!Files.isRegularFile(optionsFile)) return
            val mode = if (fullscreen) preferred else access.off
            if (access.getMode.invoke(access.config) !== mode) access.setMode.invoke(access.config, mode)
            pendingFullscreen = fullscreen
        } catch (t: Throwable) {
            fail(t)
        }
    }

    @JvmStatic fun pendingFullscreen(): Boolean? = pendingFullscreen

    @JvmStatic fun onOverlayClosed() {
        pendingFullscreen = null
    }

    @JvmStatic fun exclusive(): Boolean? {
        val access = access() ?: return null
        val window = minecraftOrNull()?.window
        if (window == null) return startupExclusive
        try {
            var preferred = access.windowPreferred.get(window)
            if (preferred == null) preferred = access.getPreferred.invoke(access.config)
            return preferred === access.exclusive
        } catch (t: Throwable) {
            fail(t)
            return null
        }
    }

    private fun cwbConfigSaved(access: Access): Boolean {
        val path = access.configFile.get(access.config) as String?
        return path != null && Files.isRegularFile(Path.of(path))
    }

    private fun readExclusive(access: Access, optionsFile: Path): Boolean? {
        if (!Files.isRegularFile(optionsFile)) return null
        var value: Boolean? = null
        var synced = false
        for (line in Files.readAllLines(optionsFile, StandardCharsets.UTF_8)) {
            if (line.startsWith(EXCLUSIVE_KEY)) value = "true" == line.substring(EXCLUSIVE_KEY.length).trim { it <= ' ' }
            else if (line.startsWith(SYNCED_KEY)) synced = true
        }
        return if (synced || !cwbConfigSaved(access)) value else null
    }
}
