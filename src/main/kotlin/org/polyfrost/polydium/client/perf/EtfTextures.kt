//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.Optional
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.resources.Identifier
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

// Entity Texture Features draws a whole model again, right after its root part, for emissive and enchanted textures
internal object EtfTextures {
    @JvmField val LOADED: Boolean = Mods.loaded("entity_texture_features")

    // either all of them are null or none is
    private val ID: MethodHandle?
    private val MANAGER: MethodHandle?
    private val PARSE: MethodHandle?
    private val EMISSIVE: MethodHandle?
    private val ENCHANTED: MethodHandle?

    init {
        var handles = arrayOfNulls<MethodHandle>(5)
        if (LOADED) {
            try {
                handles = find()
            } catch (e: ReflectiveOperationException) {
                warn(e)
            } catch (e: RuntimeException) {
                warn(e)
            } catch (e: LinkageError) {
                warn(e)
            }
        }
        ID = handles[0]
        MANAGER = handles[1]
        PARSE = handles[2]
        EMISSIVE = handles[3]
        ENCHANTED = handles[4]
    }

    private fun find(): Array<MethodHandle?> {
        val lookup = MethodHandles.publicLookup()
        val loader = EtfTextures::class.java.classLoader
        val root = "traben.entity_texture_features."
        val layer = Class.forName("${root}utils.ETFRenderLayerWithTexture", false, loader)
        val managers = Class.forName("${root}features.ETFManager", false, loader)
        val texture = Class.forName("${root}features.texture_handlers.ETFTexture", false, loader)
        val any = Any::class.java
        val bool = Boolean::class.javaPrimitiveType
        val flag = MethodType.methodType(bool, any)
        return arrayOf(
            lookup.findVirtual(layer, "etf\$getId", MethodType.methodType(Optional::class.java)).asType(MethodType.methodType(Optional::class.java, any)),
            lookup.findStatic(managers, "getInstance", MethodType.methodType(managers)).asType(MethodType.methodType(any)),
            lookup.findVirtual(managers, "parseETFTexture", MethodType.methodType(texture, Identifier::class.java)).asType(MethodType.methodType(any, any, any)),
            lookup.findVirtual(texture, "isEmissive", MethodType.methodType(bool)).asType(flag),
            lookup.findVirtual(texture, "isEnchanted", MethodType.methodType(bool)).asType(flag),
        )
    }

    private fun warn(e: Throwable) = LoggerFactory.getLogger("polydium/perf").warn("Cannot ask Entity Texture Features about its textures, so no mob is drawn from a GPU mesh: {}", e.toString())

    // Replaced when the mod forgets what it knew about every texture
    fun manager(): Any? {
        if (MANAGER == null) {
            return null
        }
        try {
            return MANAGER.invokeExact()
        } catch (ignored: Throwable) {
            return null
        }
    }

    // Unknown counts as yes
    fun redraws(type: RenderType): Boolean {
        if (!LOADED) {
            return false
        }
        if (ID == null || MANAGER == null || PARSE == null || EMISSIVE == null || ENCHANTED == null) {
            return true
        }
        try {
            val layer: Any = type
            val id = ID.invokeExact(layer) as Optional<*>
            if (id.isEmpty) {
                return false
            }
            val manager: Any? = MANAGER.invokeExact()
            val location: Any = id.get()
            val texture: Any? = PARSE.invokeExact(manager, location)
            return texture != null && (EMISSIVE.invokeExact(texture) as Boolean || ENCHANTED.invokeExact(texture) as Boolean)
        } catch (ignored: Throwable) {
            return true
        }
    }
}
//?}
