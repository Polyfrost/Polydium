//~ identifier
package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.SmallTerrainVertex;
import org.spongepowered.asm.mixin.Mixin;
//? if < 26.2
//import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Sodium Extra looks for the original line in the same source, so this has to be applied after it
//? if >= 26.3 {
@Mixin(targets = "net.minecraft.client.renderer.ShaderManager$Configs", priority = 1500)
//?} else if >= 26.2 {
/*@Mixin(targets = "net.minecraft.client.renderer.ShaderManager$CompilationCache", priority = 1500)
*///?} else {
/*@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", remap = false, priority = 1500)
*///?}
public abstract class MixinSmallVertexTransform {
    //? if >= 26.2 {
    //? if >= 26.3 {
    @ModifyReturnValue(method = "getShader", at = @At("RETURN"))
    //?} else {
    /*@ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"))
    *///?}
    private String polydium$groupTransform(String source, Identifier id) {
        return source != null && id.getNamespace().equals("sodium") && id.getPath().equals("blocks/block_layer_opaque")
                ? SmallTerrainVertex.patchTransform(source) : source;
    }
    //?} else {
    /*@ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"), require = 0, expect = 0)
    private static String polydium$groupTransform(String source, Identifier name) {
        return name.getNamespace().equals("sodium") && name.getPath().equals("blocks/block_layer_opaque.vsh")
                ? SmallTerrainVertex.patchTransform(source) : source;
    }
    *///?}
}
