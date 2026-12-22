//~ identifier
package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.5 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.DhLodDepth;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.polyfrost.polydium.client.perf.TerrainSampling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShaderManager.class)
public abstract class MixinShaderSourcePatch {
    @Unique
    private static final String polydium$TERRAIN_SHADER = "shaders/blocks/block_layer_opaque.fsh";

    //? if >= 26.3 {
    @ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    //?} else {
    /*@ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE", target = "Lorg/apache/commons/io/IOUtils;toString(Ljava/io/Reader;)Ljava/lang/String;"))
    *///?}
    private static String polydium$patchSources(String contents, @Local(argsOnly = true) Identifier location) {
        contents = SkyFarPlane.patch(location, contents);
        contents = DhLodDepth.patchFade(location.toString(), contents);
        return polydium$terrainSampling(location, contents);
    }

    @Unique
    private static String polydium$terrainSampling(Identifier location, String source) {
        if (!location.getNamespace().equals("sodium") || !location.getPath().equals(polydium$TERRAIN_SHADER)
                || IrisShaders.packInUse()) {
            return source;
        }
        return TerrainSampling.patch(source);
    }
}
//?}
