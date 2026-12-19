package org.polyfrost.polydium.compat;

import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Proxy;
import java.util.function.UnaryOperator;

public final class IrisModMenuPlaceholder {
    private IrisModMenuPlaceholder() {
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static Object factory(ClassLoader loader, UnaryOperator<Screen> screen) throws ClassNotFoundException {
        Class<?> factory = Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory", false, loader);
        return Proxy.newProxyInstance(loader, new Class<?>[]{factory}, (proxy, method, args) -> switch (method.getName()) {
            case "create" -> screen.apply((Screen) args[0]);
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "Iris placeholder factory";
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }
}
