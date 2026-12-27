package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import net.irisshaders.iris.targets.WorldRenderTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ShaderKey", remap = false)
public class MixinIrisTerrainShaderPhases {
    // Block models can be drawn in the translucent phase, where a shader without a variant for it crashes the game
    @ModifyReturnValue(method = "getRenderPhases", at = @At("RETURN"), require = 0)
    private List<WorldRenderTargets.Phase> polydium$terrainInBothPhases(List<WorldRenderTargets.Phase> phases) {
        Object key = this;
        return key == ShaderKey.TERRAIN_SOLID || key == ShaderKey.TERRAIN_CUTOUT
            ? List.of(WorldRenderTargets.Phase.OPAQUE, WorldRenderTargets.Phase.TRANSLUCENT) : phases;
    }
}
*///?}
