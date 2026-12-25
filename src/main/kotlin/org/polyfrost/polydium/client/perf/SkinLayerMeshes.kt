package org.polyfrost.polydium.client.perf

import org.slf4j.LoggerFactory

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Field

object SkinLayerMeshes {
    const val QUAD_FLOATS = 23

    private val POLYGONS: MethodHandle?
    private val CUBES: MethodHandle?
    private val PROVIDER: MethodHandle?
    private val EMPTY_PROVIDER: Any?

    init {
        var polygons: MethodHandle?
        var cubes: MethodHandle? = null
        var provider: MethodHandle? = null
        var emptyProvider: Any? = null
        try {
            val lookup = MethodHandles.lookup()
            val part = Class.forName("dev.tr7zw.skinlayers.render.CustomizableModelPart")
            polygons = getter(lookup, part.superclass, "polygonData", FloatArray::class.java)
            cubes = getter(lookup, part, "cubes", List::class.java)
            provider = lookup.unreflect(Class.forName("dev.tr7zw.skinlayers.api.SkinLayersAPI").getMethod("getMeshTransformerProvider"))
                .asType(MethodType.methodType(Any::class.java))
            emptyProvider = Class.forName("dev.tr7zw.skinlayers.api.MeshTransformerProvider").getField("EMPTY_PROVIDER").get(null)
        } catch (t: Throwable) {
            LoggerFactory.getLogger("polydium/perf").info("Skin layer batch writes disabled: {}", t.toString())
            polygons = null
        }
        POLYGONS = polygons
        CUBES = cubes
        PROVIDER = provider
        EMPTY_PROVIDER = emptyProvider
    }

    @JvmStatic private fun getter(lookup: MethodHandles.Lookup, owner: Class<*>, name: String, type: Class<*>): MethodHandle {
        val field = owner.getDeclaredField(name)
        field.setAccessible(true)
        return lookup.unreflectGetter(field).asType(MethodType.methodType(type, Any::class.java))
    }

    @JvmStatic fun polygons(mesh: Any): FloatArray? {
        if (POLYGONS == null) {
            return null
        }
        try {
            if (PROVIDER.uncheckedCast<MethodHandle>().invokeExact() !== EMPTY_PROVIDER) {
                return null
            }
            val data = POLYGONS.invokeExact(mesh) as FloatArray?
            return if (data != null && data.size % QUAD_FLOATS == 0) data else null
        } catch (ignored: Throwable) {
            return null
        }
    }

    @JvmStatic fun cubes(mesh: Any): List<*> {
        try {
            return CUBES.uncheckedCast<MethodHandle>().invokeExact(mesh) as List<*>
        } catch (ignored: Throwable) {
            return listOf<Any>()
        }
    }
}
