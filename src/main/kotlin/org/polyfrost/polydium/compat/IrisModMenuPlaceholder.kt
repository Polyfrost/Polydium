package org.polyfrost.polydium.compat

import net.minecraft.client.gui.screens.Screen
import org.polyfrost.polydium.client.perf.uncheckedCast

import java.lang.reflect.Proxy
import java.util.function.UnaryOperator

object IrisModMenuPlaceholder {
    @JvmStatic fun factory(loader: ClassLoader, screen: UnaryOperator<Screen>): Any {
        val factory = Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory", false, loader)
        return Proxy.newProxyInstance(loader, arrayOf(factory)) { proxy, method, args -> when (method.name) {
            "create" -> screen.apply(args[0].uncheckedCast<Screen>())
            "hashCode" -> System.identityHashCode(proxy)
            "equals" -> proxy === args[0]
            "toString" -> "Iris placeholder factory"
            else -> throw UnsupportedOperationException(method.name)
        } }
    }
}
