package org.polyfrost.polydium.client.perf

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

object DynamicLightSourceAccess {
    private val X: MethodHandle
    private val Y: MethodHandle
    private val Z: MethodHandle
    private val LUMINANCE: MethodHandle

    init {
        try {
            val source = Class.forName("dev.lambdaurora.lambdynlights.engine.source.EntityDynamicLightSource")
            val lookup = MethodHandles.publicLookup()
            val toDouble = MethodType.methodType(Double::class.java, Any::class.java)
            X = lookup.findVirtual(source, "getDynamicLightX", MethodType.methodType(Double::class.java)).asType(toDouble)
            Y = lookup.findVirtual(source, "getDynamicLightY", MethodType.methodType(Double::class.java)).asType(toDouble)
            Z = lookup.findVirtual(source, "getDynamicLightZ", MethodType.methodType(Double::class.java)).asType(toDouble)
            LUMINANCE = lookup.findVirtual(source, "getLuminance", MethodType.methodType(Int::class.java)).asType(MethodType.methodType(Int::class.java, Any::class.java))
        } catch (e: ReflectiveOperationException) {
            throw ExceptionInInitializerError(e)
        }
    }

    @JvmStatic fun x(source: Any): Double {
        try {
            return X.invokeExact(source) as Double
        } catch (t: Throwable) {
            throw sneaky<RuntimeException>(t)
        }
    }

    @JvmStatic fun y(source: Any): Double {
        try {
            return Y.invokeExact(source) as Double
        } catch (t: Throwable) {
            throw sneaky<RuntimeException>(t)
        }
    }

    @JvmStatic fun z(source: Any): Double {
        try {
            return Z.invokeExact(source) as Double
        } catch (t: Throwable) {
            throw sneaky<RuntimeException>(t)
        }
    }

    @JvmStatic fun luminance(source: Any): Int {
        try {
            return LUMINANCE.invokeExact(source) as Int
        } catch (t: Throwable) {
            throw sneaky<RuntimeException>(t)
        }
    }

    @Suppress("UNCHECKED_CAST") // sneaky throw, the cast is erased on purpose
    @JvmStatic private fun <T : Throwable> sneaky(t: Throwable): RuntimeException {
        throw t as T
    }
}
