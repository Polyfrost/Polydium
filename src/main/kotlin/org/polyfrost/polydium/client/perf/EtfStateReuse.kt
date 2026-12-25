package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem
import java.lang.invoke.LambdaMetafactory
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import net.minecraft.world.entity.Entity
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

object EtfStateReuse {
    private val ETF = Mods.loaded("entity_texture_features")
    private const val ETF_PACKAGE = "traben.entity_texture_features."
    internal const val ETF_STATE = "traben.entity_texture_features.features.state.ETFEntityRenderStateViaReference"
    internal const val EMF_STATE = "traben.entity_model_features.models.animation.state.EMFEntityRenderStateViaReference"
    private val RESET = MethodType.methodType(Void.TYPE, Any::class.java)
    private val RESETTERS: ClassValue<MethodHandle?> = object : ClassValue<MethodHandle?>() {
        override fun computeValue(type: Class<*>): MethodHandle? = if (type.name == ETF_STATE || type.name == EMF_STATE) resetter(type) else null
    }

    private var tried = false
    private var original: Any? = null
    private var originalMake: MethodHandle? = null
    private var reusedEntity: Entity? = null
    private var trackedEntity: Entity? = null
    private var idleEntity: Entity? = null

    @JvmStatic internal fun expect(entity: Entity, reused: Boolean) {
        if (originalMake == null) {
            reusedEntity = null
            trackedEntity = null
            return
        }
        reusedEntity = if (reused) entity else null
        trackedEntity = if (reused) null else entity
    }

    @JvmStatic internal fun expectIdle(entity: Entity?) {
        idleEntity = entity
    }

    @JvmStatic internal fun clear() {
        reusedEntity = null
        trackedEntity = null
        idleEntity = null
    }

    @JvmStatic internal fun install() {
        if (tried || !ETF)
            return
        tried = true
        try {
            val lookup = MethodHandles.lookup()
            val loader = EtfStateReuse::class.java.classLoader
            val etf = Class.forName("${ETF_PACKAGE}ETF", true, loader)
            val init = Class.forName("${ETF_PACKAGE}features.state.ETFEntityRenderState\$ETFRenderStateInit", true, loader)
            val etfEntity = Class.forName("${ETF_PACKAGE}utils.ETFEntity", true, loader)
            val state = Class.forName("${ETF_PACKAGE}features.state.ETFEntityRenderState", true, loader)
            val field = etf.getField("etfRenderStateConstructor")
            val current = field.get(null)
            if (current == null)
                return
            originalMake = lookup.findVirtual(init, "make", MethodType.methodType(state, etfEntity))
                .asType(MethodType.methodType(Any::class.java, Any::class.java, Any::class.java))
            original = current
            val makeType = MethodType.methodType(state, etfEntity)
            val make = lookup.findStatic(EtfStateReuse::class.java, "make", MethodType.methodType(Any::class.java, Any::class.java))
            // MethodHandleProxies allocates an argument array per call before Java 22
            field.set(null, LambdaMetafactory.metafactory(lookup, "make", MethodType.methodType(init), makeType, make, makeType).target.invoke())
        } catch (e: Throwable) {
            originalMake = null
            LoggerFactory.getLogger("polydium/perf").info("ETF state reuse disabled: {}", e.toString())
        }
    }

    @JvmStatic private fun make(entity: Any?): Any? {
        if (entity != null && entity === idleEntity && RenderSystem.isOnRenderThread()) {
            reusedEntity = null
            trackedEntity = null
            idleEntity = null
            return EtfIdle.placeholder()
        }
        // install sets it before ETF can call this
        val originalMake = originalMake.uncheckedCast<MethodHandle>()
        val target: Any? = entity // a smart cast would change the exact call's signature
        if (entity == null || (entity !== reusedEntity && entity !== trackedEntity) || !RenderSystem.isOnRenderThread())
            return originalMake.invokeExact(original, target)
        val reused = entity === reusedEntity
        reusedEntity = null
        trackedEntity = null
        val holder = entity as EntityStateHolder
        var state = holder.`polydium$etfState`()
        if (reused && state != null) {
            val reset = RESETTERS.get(state.javaClass)
            if (reset != null) {
                reset.invokeExact(state)
                return state
            }
        }
        state = originalMake.invokeExact(original, target)
        holder.`polydium$setEtfState`(if (state != null && RESETTERS.get(state.javaClass) != null) state else null)
        return state
    }

    @JvmStatic internal fun resetter(type: Class<*>): MethodHandle? {
        try {
            var constructor: Constructor<*>? = null
            for (candidate in type.constructors) {
                if (candidate.parameterCount == 1)
                    constructor = candidate
            }
            if (constructor == null)
                return null
            val template = constructor.newInstance(null)
            val copyType = MethodType.methodType(Void.TYPE, Any::class.java, Any::class.java)
            var copyAll = MethodHandles.empty(copyType)
            var owner: Class<*> = type
            while (owner !== Any::class.java) {
                val lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup())
                for (field in owner.declaredFields) {
                    if ((field.modifiers and (Modifier.STATIC or Modifier.FINAL)) != 0 || field.name.startsWith("polydium\$"))
                        continue
                    val copy = MethodHandles.filterArguments(lookup.unreflectSetter(field), 1, lookup.unreflectGetter(field))
                    copyAll = MethodHandles.foldArguments(copy.asType(copyType), copyAll)
                }
                owner = owner.superclass
            }
            return MethodHandles.insertArguments(copyAll, 1, template).asType(RESET)
        } catch (e: ReflectiveOperationException) {
            LoggerFactory.getLogger("polydium/perf").info("ETF state reuse disabled for {}: {}", type.name, e.toString())
            return null
        } catch (e: RuntimeException) {
            LoggerFactory.getLogger("polydium/perf").info("ETF state reuse disabled for {}: {}", type.name, e.toString())
            return null
        }
    }
}
//?}
