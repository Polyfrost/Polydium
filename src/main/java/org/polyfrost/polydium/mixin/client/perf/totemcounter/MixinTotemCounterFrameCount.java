package org.polyfrost.polydium.mixin.client.perf.totemcounter;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Player;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.polyfrost.polydium.client.perf.TotemCounterPops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Pseudo
@Mixin(targets = "net.uku3lig.totemcounter.TotemCounter", remap = false)
public abstract class MixinTotemCounterFrameCount {
    @Unique
    private static long polydium$countedFrame = -1;

    @Unique
    private static int polydium$countedPlayer;

    @Unique
    private static int polydium$count;

    // The HUD and both experience bar hooks each count the whole inventory. It can't change while one frame draws.
    @WrapMethod(method = "getCount", remap = false, require = 0, expect = 0)
    private static int polydium$countOncePerFrame(Player player, Operation<Integer> original) {
        if (player == null) return original.call(player);
        if (polydium$countedFrame != PerfClock.frame || polydium$countedPlayer != player.getId()) {
            polydium$count = original.call(player);
            polydium$countedFrame = PerfClock.frame;
            polydium$countedPlayer = player.getId();
        }
        return polydium$count;
    }

    @ModifyReturnValue(method = "getPops", at = @At("RETURN"), remap = false, require = 0, expect = 0)
    private static Map<?, ?> polydium$sharePops(Map<?, ?> pops) {
        TotemCounterPops.pops = pops;
        return pops;
    }
}
//?}
