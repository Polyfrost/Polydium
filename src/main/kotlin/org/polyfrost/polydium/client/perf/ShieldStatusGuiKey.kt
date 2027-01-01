package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import net.minecraft.client.renderer.item.TrackingItemStackRenderState
import net.minecraft.world.item.ItemDisplayContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.function.Function

/**
 * Shield Status marks every GUI shield as animated so its cooldown colour stays current, which redraws the
 * shield into the item atlas every frame. Adding the shield's current look to its model identity instead
 * redraws it only when that look changes.
 */
object ShieldStatusGuiKey {
    private val LOGGER = LoggerFactory.getLogger("polydium/perf")
    private const val MAX_CACHED = 512
    private val IDENTITY_TEXT: MutableMap<Any, String> = HashMap()

    private var failed = false
    private var access: Access? = null

    @JvmRecord data class Key(val color: Int, val sheet: Any?, val banner: Any?)

    /**
     * Shield Status' own shield test, `identity.toString().contains("shield")`, cached per identity.
     */
    @JvmStatic fun identityText(identity: Any, toString: Function<Any, String>): String {
        if (identity !is List<*>) return toString.apply(identity)
        val cached = IDENTITY_TEXT[identity]
        if (cached != null) return cached
        val text = if (toString.apply(identity).contains("shield")) "shield" else ""
        if (IDENTITY_TEXT.size >= MAX_CACHED) IDENTITY_TEXT.clear()
        IDENTITY_TEXT.put(ArrayList(identity), text)
        return text
    }

    @JvmStatic fun append(item: TrackingItemStackRenderState) {
        val identity = item.modelIdentity
        if (identityText(identity, Any::toString).isEmpty()) return
        val key = current(identity)
        if (key != null) item.appendModelIdentityElement(key)
    }

    @JvmStatic fun keyed(identity: Any): Boolean = identity is List<*> && !identity.isEmpty() && identity.last() is Key

    @JvmStatic private fun current(identity: Any): Key? {
        if (failed) return null
        try {
            val access = access ?: Access().also { access = it }
            if (!(access.modEnabled.invoke() as Boolean)) return null
            // Same player pick Shield Status makes when it draws a GUI shield
            access.checkDisplayContext.invoke(ItemDisplayContext.GUI)
            access.beginIcon?.invoke(identity)
            access.extract.invoke(access.state)
            val color = access.tintedColor.invoke(access.state)
            return Key(if (color == null) -1 else access.rgb.invoke(color) as Int, access.shieldSheet.invoke(access.state), access.banner.invoke(access.state))
        } catch (t: Throwable) {
            failed = true
            LOGGER.warn("Shield Status GUI shields will redraw every frame: its render state could not be read", t)
            return null
        }
    }

    private class Access {
        private val lookup = MethodHandles.publicLookup()
        private val configState = Class.forName("walksy.shieldstatus.render.ShieldSpecialConfigState")

        @JvmField val modEnabled: MethodHandle = lookup.unreflectGetter(Class.forName("walksy.shieldstatus.config.ShieldStatusConfig").getField("modEnabled"))

        @JvmField val checkDisplayContext: MethodHandle = lookup.findStatic(Class.forName("walksy.shieldstatus.ShieldStatus"), "checkDisplayContext", MethodType.methodType(Void.TYPE, ItemDisplayContext::class.java))

        private val byLocation = configState.methods.any { it.name == "extractConfigState" && it.parameterCount == 1 }

        @JvmField val beginIcon: MethodHandle? = if (byLocation) {
            lookup.findStatic(Class.forName("walksy.shieldstatus.render.ShieldLocation"), "beginIcon", MethodType.methodType(Void.TYPE, Any::class.java))
        } else {
            null
        }

        @JvmField val extract: MethodHandle = if (byLocation) {
            MethodHandles.insertArguments(lookup.findVirtual(configState, "extractConfigState", MethodType.methodType(Void.TYPE, ItemDisplayContext::class.java)), 1, ItemDisplayContext.GUI)
        } else {
            lookup.findVirtual(configState, "extractConfigState", MethodType.methodType(Void.TYPE))
        }

        @JvmField val tintedColor: MethodHandle = lookup.unreflectGetter(configState.getField("tintedColor"))

        @JvmField val shieldSheet: MethodHandle = lookup.unreflectGetter(configState.getField("shieldSheet"))

        @JvmField val banner: MethodHandle = lookup.unreflectGetter(configState.getField("banner"))

        @JvmField val rgb: MethodHandle = lookup.findVirtual(configState.getField("tintedColor").type, "getRGB", MethodType.methodType(Int::class.java))

        @JvmField val state: Any = configState.getConstructor().newInstance()
    }
}
//?}
