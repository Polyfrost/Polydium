package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.TerrainSampling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Only Sodium's unchanged source is patched, so this has to run before other mods' changes to it
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", remap = false, priority = 500)
public abstract class MixinTerrainRgssSkip {
    @ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"))
    private static String polydium$terrainSampling(String source, Identifier name) {
        if (!name.getNamespace().equals("sodium") || !name.getPath().equals("blocks/block_layer_opaque.fsh")
                || IrisShaders.packInUse()) {
            return source;
        }
        return TerrainSampling.patch(source);
    }
}
//?}
