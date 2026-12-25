package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.11 {
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.model.geom.ModelPart;
import org.polyfrost.polydium.client.perf.SodiumModelParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndCrystalModel.class)
public abstract class MixinEndCrystalModelFullRender {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$keepCrystalGlowParts(ModelPart root, CallbackInfo ci) {
        if (!SodiumModelParts.CRYSTAL_GLOW) {
            return;
        }
        EndCrystalModel model = (EndCrystalModel) (Object) this;
        SodiumModelParts.keepFullRender(model.outerGlass);
        SodiumModelParts.keepFullRender(model.innerGlass);
        SodiumModelParts.keepFullRender(model.cube);
    }
}
//?}
