package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Modifier
import java.util.concurrent.CompletableFuture
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.world.entity.Avatar
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.animal.chicken.Chicken
import net.minecraft.world.entity.animal.cow.MushroomCow
import net.minecraft.world.entity.animal.pig.Pig
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

/**
 * Leaves vanilla mobs without an ETF/EMF state while no loaded resource and no setting can give them a variant, a glowing texture or a
 * custom model. ETF and EMF then treat them like anything else they don't track.
 */
object EtfIdle {
    private val LOGGER = LoggerFactory.getLogger("polydium/perf")
    private const val ETF = "traben.entity_texture_features."
    private const val EMF = "traben.entity_model_features."
    private const val ELIGIBLE: Byte = 1
    private const val NOT_ELIGIBLE: Byte = 2

    /**
     * Everything read from ETF and EMF, or null when one of them isn't as expected. Also null with Java assertions on, because ETF then
     * asserts that every render state has one of its own.
     */
    private val ACCESS: Access? = if (Mods.loaded("entity_texture_features") && !EntityRenderState::class.java.desiredAssertionStatus()) openAccess() else null

    // Constants, so the JIT can inline the calls made for each mob
    private val NULL_STATE: Any? = ACCESS?.nullState
    private val STATE_GETTER: MethodHandle? = ACCESS?.stateGetter
    private val STATE_SETTER: MethodHandle? = ACCESS?.stateSetter

    private var scan: Scan? = null
    private var idle = false
    private var stripRuns = false
    private var logged = false

    /**
     * Once per entity extraction pass, on the render thread.
     */
    internal fun begin() {
        if (ACCESS == null)
            return
        val minecraft = Minecraft.getInstance()
        // While resources load, the old ETF and EMF caches can already meet new models and textures
        if (/*? if >= 26.2 {*/minecraft.gui.overlay()/*?} else {*//*minecraft.overlay*//*?}*/ != null) {
            idle = false
            return
        }
        val reason = try {
            // ETF makes a new manager after every resource reload, settings change and disconnect
            val manager: Any? = ACCESS.manager.invokeExact()
            var current = scan
            if (current == null || current.manager !== manager) {
                current = Scan(manager)
                scan = current
                current.start(minecraft.resourceManager)
            }
            if (!current.done) {
                idle = false
                return
            }
            current.reason ?: ACCESS.settingsReason()
        } catch (e: Throwable) {
            e.toString()
        }
        idle = reason == null
        if (!idle && !logged) {
            logged = true
            LOGGER.info("Not skipping ETF and EMF work for mobs: {}", reason)
        }
    }

    /**
     * Whether ETF should get no state for this entity. Only asked while its render state is being extracted in the level pass.
     */
    internal fun skips(entity: Entity, holder: EntityStateHolder): Boolean {
        // stripRuns: the placeholder must never be left in a render state
        if (!idle || !stripRuns)
            return false
        var kind = holder.`polydium$etfIdleKind`()
        if (kind.toInt() == 0) {
            kind = if (eligible(entity.javaClass)) ELIGIBLE else NOT_ELIGIBLE
            holder.`polydium$setEtfIdleKind`(kind)
        }
        return kind == ELIGIBLE
    }

    // Players have skin features; mooshroom mushrooms and EMF's warm chicken and pig models read the state themselves
    internal fun eligible(type: Class<*>): Boolean = type.name.startsWith("net.minecraft.")
        && LivingEntity::class.java.isAssignableFrom(type)
        && !Avatar::class.java.isAssignableFrom(type)
        && !MushroomCow::class.java.isAssignableFrom(type)
        && !Chicken::class.java.isAssignableFrom(type)
        && !Pig::class.java.isAssignableFrom(type)

    /**
     * What ETF is given instead of a new state; [strip] takes it out again.
     */
    internal fun placeholder(): Any? = NULL_STATE

    /**
     * After all of a render state's extraction, ETF's included.
     */
    @JvmStatic fun strip(state: EntityRenderState) {
        if (STATE_GETTER == null || STATE_SETTER == null)
            return
        stripRuns = true
        val none: Any? = null
        try {
            if (STATE_GETTER.invokeExact(state) === NULL_STATE)
                STATE_SETTER.invokeExact(state, none)
        } catch (e: Throwable) {
            throw IllegalStateException(e)
        }
    }

    /**
     * Whether mounting nothing on ETF's empty stack, and taking it off again, can be left out: both change nothing ETF reads.
     */
    @JvmStatic fun skipsEmptyMount(): Boolean = idle && RenderSystem.isOnRenderThread()

    private class Scan(@JvmField val manager: Any?) {
        // Written before done, which publishes it
        @JvmField var reason: String? = null

        @Volatile @JvmField var done = false

        fun start(resources: ResourceManager) {
            CompletableFuture.runAsync {
                this.reason = try {
                    resourceReason(resources)
                } catch (e: Throwable) {
                    "could not list resources: $e"
                } finally {
                    ZipPackIndex.clear()
                }
                this.done = true
            }
        }
    }

    private fun resourceReason(manager: ResourceManager): String? {
        val ids = HashSet<String>()
        for (directory in arrayOf("optifine", "etf", "emf", "textures"))
            for (id in manager.listResources(directory) { true }.keys)
                ids.add(id.toString())
        return resourceReason(ids)
    }

    /**
     * The first resource that lets ETF or EMF change a mob, given all "namespace:path" ids under optifine, etf, emf and textures; null if none.
     */
    internal fun resourceReason(ids: Set<String>): String? {
        for (id in ids)
            if (changesMobs(id, ids))
                return "found $id"
        return null
    }

    @Suppress("ReturnCount") // each kind of path gets its own answer
    private fun changesMobs(id: String, ids: Set<String>): Boolean {
        val path = id.substring(id.indexOf(':') + 1)
        if (!path.startsWith("textures/"))
            // Skies, connected textures and colour maps belong to other mods; anything else there may be for ETF or EMF
            return !path.startsWith("optifine/sky/") && !path.startsWith("optifine/ctm/") && !path.startsWith("optifine/colormap/")
        if (path.endsWith(".properties"))
            return true
        // Particles (sga_e.png, explosion_12.png) and menus (the downloaded realms:textures/gui/images/12.png) are on no mob
        if (!path.endsWith(".png") || path.startsWith("textures/particle/") || path.startsWith("textures/gui/"))
            return false
        if (path.endsWith("_e.png") || path.endsWith("_blink.png") || path.endsWith("_blink2.png") || path.endsWith("_enchant.png"))
            return true
        // Vanilla's debug2.png and aztec2.png are no variants
        if (!path.endsWith("2.png") || path.startsWith("textures/block/") || path.startsWith("textures/painting/"))
            return false
        // cow2.png is a variant of cow.png, and wolf1.2.png one of wolf1.png
        val base = id.substring(0, id.length - "2.png".length)
        return ids.contains("$base.png") || (base.endsWith(".") && ids.contains("${base}png"))
    }

    /**
     * Whether a setting has the value with which ETF and EMF do nothing of their own; an enum is given by its constant's name.
     */
    internal fun harmless(value: Any?, expected: Any): Boolean = when (value) {
        is Map<*, *> -> value.isEmpty()
        is Enum<*> -> expected == value.name
        else -> expected == value
    }

    private fun openAccess(): Access? {
        try {
            return Access()
        } catch (e: ReflectiveOperationException) {
            LOGGER.info("Not skipping ETF and EMF work for mobs: {}", e.toString())
        } catch (e: RuntimeException) {
            LOGGER.info("Not skipping ETF and EMF work for mobs: {}", e.toString())
        } catch (e: LinkageError) {
            LOGGER.info("Not skipping ETF and EMF work for mobs: {}", e.toString())
        }
        return null
    }

    private fun find(name: String): Class<*> = Class.forName(name, false, EtfIdle::class.java.classLoader)

    private class Setting(@JvmField val name: String, @JvmField val getter: MethodHandle, @JvmField val expected: Any)

    private class Access {
        @JvmField val nullState: Any

        @JvmField val stateGetter: MethodHandle

        @JvmField val stateSetter: MethodHandle

        @JvmField val manager: MethodHandle
        private val etfConfig: MethodHandle
        private val emfConfig: MethodHandle?
        private val etfSettings: Array<Setting>
        private val emfSettings: Array<Setting>

        init {
            val lookup = MethodHandles.lookup()
            val state = find("${ETF}features.state.ETFEntityRenderState")
            val holders = EntityRenderState::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) && it.type == state }
            if (holders.size > 1)
                throw NoSuchFieldException("more than one ETF state in EntityRenderState")
            nullState = state.getField("NULL").get(null) ?: throw NoSuchFieldException("no empty ETF state")
            val holder = holders.firstOrNull() ?: throw NoSuchFieldException("no ETF state in EntityRenderState")
            val own = MethodHandles.privateLookupIn(EntityRenderState::class.java, lookup)
            stateGetter = own.unreflectGetter(holder).asType(MethodType.methodType(Any::class.java, EntityRenderState::class.java))
            stateSetter = own.unreflectSetter(holder).asType(MethodType.methodType(Void.TYPE, EntityRenderState::class.java, Any::class.java))
            manager = lookup.unreflect(find("${ETF}features.ETFManager").getMethod("getInstance")).asType(MethodType.methodType(Any::class.java))

            etfConfig = config(lookup, "${ETF}ETF")
            etfSettings = settings(
                lookup, find("${ETF}config.ETFConfig"),
                "debugLoggingMode" to "None", "stackDebugPrinting" to false, "logTextureDataInitialization" to false,
                "entityRandomOverrides" to NO_OVERRIDES, "entityEmissiveOverrides" to NO_OVERRIDES, "entityEmissiveBrightOverrides" to NO_OVERRIDES,
                "entityRenderLayerOverrides" to NO_OVERRIDES, "entityLightOverrides" to NO_OVERRIDES,
            )
            if (Mods.loaded("entity_model_features")) {
                emfConfig = config(lookup, "${EMF}EMF")
                emfSettings = settings(
                    lookup, find("${EMF}config.EMFConfig"),
                    "renderModeChoice" to "NORMAL", "entityRenderModeOverrides" to NO_OVERRIDES, "debugOnRightClick" to false,
                )
            } else {
                emfConfig = null
                emfSettings = emptyArray()
            }
        }

        private fun config(lookup: MethodHandles.Lookup, main: String): MethodHandle {
            val handler = lookup.unreflect(find(main).getMethod("config"))
            val config = lookup.unreflect(handler.type().returnType().getMethod("getConfig"))
            return MethodHandles.filterReturnValue(handler, config).asType(MethodType.methodType(Any::class.java))
        }

        private fun settings(lookup: MethodHandles.Lookup, config: Class<*>, vararg expected: Pair<String, Any>): Array<Setting> {
            val getter = MethodType.methodType(Any::class.java, Any::class.java)
            return Array(expected.size) { i ->
                val (name, value) = expected[i]
                Setting(name, lookup.unreflectGetter(config.getField(name)).asType(getter), value)
            }
        }

        fun settingsReason(): String? {
            val reason = settingsReason("ETF", etfConfig.invokeExact(), etfSettings)
            return if (reason != null || emfConfig == null) reason else settingsReason("EMF", emfConfig.invokeExact(), emfSettings)
        }

        private fun settingsReason(mod: String, config: Any?, settings: Array<Setting>): String? {
            for (setting in settings)
                if (!harmless(setting.getter.invokeExact(config), setting.expected))
                    return "$mod setting ${setting.name}"
            return null
        }

        private companion object {
            private val NO_OVERRIDES = emptyMap<Any, Any>()
        }
    }
}
//?}
