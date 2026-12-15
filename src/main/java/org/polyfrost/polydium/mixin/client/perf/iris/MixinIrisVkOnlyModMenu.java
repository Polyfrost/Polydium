package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.compat.sodium.config.ShaderPackScreenPlaceholder;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.modmenu.ModMenuIntegration", remap = false)
public class MixinIrisVkOnlyModMenu {

    @Coerce
    @WrapMethod(method = "getModConfigScreenFactory")
    private Object polydium$vkOnly(Operation<Object> original) throws ClassNotFoundException {
        Object factory = original.call();
        ClassLoader loader = getClass().getClassLoader();
        Class<?> type = Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory", false, loader);
        return Proxy.newProxyInstance(loader, new Class<?>[]{type}, (proxy, method, args) -> switch (method.getName()) {
            case "create" -> Iris.getIrisConfig() == null ? new ShaderPackScreenPlaceholder((Screen) args[0]) : method.invoke(factory, args);
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "toString" -> "Iris Vulkan placeholder factory";
            default -> method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : method.invoke(factory, args);
        });
    }
}
*///?}
