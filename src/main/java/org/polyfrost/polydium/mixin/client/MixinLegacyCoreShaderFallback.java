package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.polyfrost.polydium.client.LegacyCoreShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(ShaderManager.class)
public abstract class MixinLegacyCoreShaderFallback {
    @ModifyExpressionValue(
        method = "loadConfigs",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/ResourceManager;listResources(Ljava/lang/String;Lnet/minecraft/server/packs/resources/ResourceManager$Selector;)Ljava/util/Map;")
    )
    private static Map<Identifier, Resource> polydium$collectFallbacks(Map<Identifier, Resource> files, @Local(argsOnly = true) ResourceManager manager) {
        return LegacyCoreShaders.files(files, manager);
    }

    @ModifyReturnValue(method = "loadConfigs", at = @At("RETURN"))
    private static ShaderManager.Configs polydium$attachFallbacks(ShaderManager.Configs configs, @Local(argsOnly = true) ResourceManager manager) {
        LegacyCoreShaders.attach(configs, manager, m -> loadConfigs(m));
        return configs;
    }

    @Shadow
    private static ShaderManager.Configs loadConfigs(ResourceManager manager) {
        throw new AssertionError();
    }
}
//?}
