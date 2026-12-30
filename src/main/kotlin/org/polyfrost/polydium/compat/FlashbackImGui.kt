package org.polyfrost.polydium.compat

import org.slf4j.LoggerFactory
import java.lang.reflect.Field
import java.lang.reflect.Method

object FlashbackImGui {
    // Flashback has no ImGui native for Windows or Linux on ARM64
    @JvmField val AVAILABLE: Boolean = load()

    private class Contexts(val replay: Field, val current: Method, val select: Method)

    private val contexts: Contexts? by lazy(LazyThreadSafetyMode.NONE) {
        try {
            val imgui = Class.forName("imgui.moulberry90.ImGui")
            val context = Class.forName("imgui.moulberry90.internal.ImGuiContext")
            val replay = Class.forName("com.moulberry.flashback.editor.ui.ReplayUI").getDeclaredField("imGuiContext")
            replay.isAccessible = true
            Contexts(replay, imgui.getMethod("getCurrentContext"), imgui.getMethod("setCurrentContext", context))
        } catch (e: ReflectiveOperationException) {
            LoggerFactory.getLogger("Polydium").warn("Could not find Flashback's ImGui context", e)
            null
        }
    }

    @JvmStatic
    fun enterReplayContext(): Any? {
        val contexts = contexts ?: return null
        val replay = contexts.replay.get(null) ?: return null
        val previous = contexts.current.invoke(null)
        contexts.select.invoke(null, replay)
        return previous
    }

    @JvmStatic
    fun leaveReplayContext(previous: Any?) {
        if (previous != null) contexts?.select?.invoke(null, previous)
    }

    private fun load(): Boolean {
        try {
            Class.forName("imgui.moulberry90.ImGui")
            return true
        } catch (e: ClassNotFoundException) {
            LoggerFactory.getLogger("Polydium").warn("Flashback's replay editor is unavailable, its ImGui library could not be loaded", e)
            return false
        } catch (e: LinkageError) {
            LoggerFactory.getLogger("Polydium").warn("Flashback's replay editor is unavailable, its ImGui library could not be loaded", e)
            return false
        }
    }
}
