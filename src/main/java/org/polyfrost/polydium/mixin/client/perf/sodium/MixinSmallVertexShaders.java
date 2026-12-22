package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.SmallTerrainVertex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
public abstract class MixinSmallVertexShaders {
    @ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String polydium$smallVertexDecode(String source, @Local(argsOnly = true) Identifier location) {
        return location.getNamespace().equals("sodium") && location.getPath().equals("shaders/blocks/block_layer_opaque.vsh")
                ? SmallTerrainVertex.patchVertexSource(source) : source;
    }

    @ModifyExpressionValue(method = "loadInclude", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String polydium$checkVertexInclude(String source, @Local(argsOnly = true) Identifier location) {
        if (location.getNamespace().equals("sodium") && location.getPath().equals("shaders/include/chunk_vertex.glsl"))
            SmallTerrainVertex.checkInclude(source);
        return source;
    }

    @Inject(method = "apply", at = @At("RETURN"))
    private void polydium$sourcesApplied(CallbackInfo ci) {
        SmallTerrainVertex.sourcesApplied();
    }
}
//?}
