package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.2 {
//? if < 26.4
/*import org.polyfrost.polydium.mesh.Nvidium;*/
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caffeinemc.mods.sodium.client.gpu.device.backend.DrawBackend;
import org.polyfrost.polydium.client.perf.SodiumGlIndirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gpu.device.backend.DrawBackend", remap = false)
public abstract class MixinIndirectTerrainDraws {
    @ModifyReturnValue(method = "chooseBackend", at = @At("RETURN"))
    private static DrawBackend polydium$preferIndirect(DrawBackend backend) {
        if (backend == DrawBackend.VK_MULTIDRAW &&/*? if < 26.4 {*//* (!Nvidium.IS_ENABLED || Nvidium.VULKAN) &&*//*?}*/ SodiumGlIndirect.vanillaAllowsMultiDrawIndirect()) {
            return DrawBackend.VK_INDIRECT;
        }
        return backend;
    }
}
//?}
