package org.polyfrost.polydium.mixin.client.compat.sodiumextra;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.compat.SodiumExtraFog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.flashyreese.mods.sodiumextra.client.fog.FogShaderTransformer", remap = false)
public abstract class MixinFogVaryingLocations {
    @ModifyReturnValue(method = "injectRenderDistanceShape", at = @At("RETURN"), require = 0)
    private static @Nullable String polydium$moveVaryings(@Nullable String source) {
        return source == null ? null : SodiumExtraFog.moveVaryings(source);
    }
}
//?}
