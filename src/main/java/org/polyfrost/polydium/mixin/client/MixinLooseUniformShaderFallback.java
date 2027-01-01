package org.polyfrost.polydium.mixin.client;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.polyfrost.polydium.client.LooseUniformShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(ShaderManager.class)
public abstract class MixinLooseUniformShaderFallback {
    @ModifyExpressionValue(
        method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/client/renderer/ShaderManager$Configs;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/ResourceManager;listResources(Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Map;")
    )
    private Map<Identifier, Resource> polydium$replaceBrokenShaders(Map<Identifier, Resource> files, @Local(argsOnly = true) ResourceManager manager) {
        return LooseUniformShaders.replaceBroken(files, manager);
    }
}
*///?}
