package org.polyfrost.polydium.mixin.client.perf.lambdabettergrass;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdabettergrass.metadata.layer.LBGLayerTypeData", remap = false)
public abstract class MixinLayerMatchLoop {
    @Shadow
    @Final
    private List<? extends Predicate<BlockState>> matchers;

    // Vanilla streams the matchers with a capturing lambda; the empty case allocates nothing
    @AllowInjector.OriginalCall(reason = "Runs for every block meshed; no known mod hooks it")
    @WrapMethod(method = "match")
    private boolean polydium$inline$matchLoop(BlockState state, Operation<Boolean> original) {
        List<? extends Predicate<BlockState>> matchers = this.matchers;
        int size = matchers.size();
        if (size == 0)
            return original.call(state);

        for (int i = 0; i < size; i++) {
            if (matchers.get(i).test(state))
                return true;
        }
        return false;
    }
}
