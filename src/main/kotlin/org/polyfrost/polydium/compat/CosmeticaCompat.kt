package org.polyfrost.polydium.compat

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.reflect.Field

object CosmeticaCompat {
    private val PREPARED_ICON: MethodHandle? = preparedIcon()

    @JvmStatic fun iconPending(): Boolean {
        if (PREPARED_ICON == null) {
            return false
        }
        try {
            return PREPARED_ICON.invoke() != null
        } catch (ignored: Throwable) {
            return false
        }
    }

    private fun preparedIcon(): MethodHandle? {
        if (!Mods.loaded("cosmetica-core")) {
            return null
        }
        try {
            val field = Class.forName("cc.cosmetica.core.impl.NametagRenderer", false, CosmeticaCompat::class.java.classLoader).getDeclaredField("preparedIcon")
            field.setAccessible(true)
            return MethodHandles.lookup().unreflectGetter(field)
        } catch (ignored: ReflectiveOperationException) {
            return null
        } catch (ignored: RuntimeException) {
            return null
        }
    }
}
