package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.irisshaders.iris.compat.sodium.config.ShaderPackScreenPlaceholder;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import org.polyfrost.polydium.compat.IrisModMenuPlaceholder;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.modmenu.ModMenuIntegration", remap = false)
public class MixinIrisVkOnlyModMenu {

    @Coerce
    @WrapMethod(method = "getModConfigScreenFactory")
    private Object polydium$vkOnly(Operation<Object> original) throws ClassNotFoundException {
        return IrisMixinPlugin.usingVulkan && !IrisVulkanGate.applied ? IrisModMenuPlaceholder.factory(getClass().getClassLoader(), ShaderPackScreenPlaceholder::new) : original.call();
    }
}
*///?}
