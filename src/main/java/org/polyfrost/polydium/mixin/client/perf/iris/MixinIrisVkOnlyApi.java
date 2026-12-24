package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.irisshaders.iris.apiimpl.IrisApiV0Impl;
import net.irisshaders.iris.compat.sodium.config.ShaderPackScreenPlaceholder;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = IrisApiV0Impl.class, remap = false)
public class MixinIrisVkOnlyApi {

    @WrapMethod(method = "openMainIrisScreenObj")
    private Object polydium$vkOnly(Object parent, Operation<Object> original) {
        return IrisMixinPlugin.usingVulkan ? new ShaderPackScreenPlaceholder((Screen) parent) : original.call(parent);
    }
}
*///?}
