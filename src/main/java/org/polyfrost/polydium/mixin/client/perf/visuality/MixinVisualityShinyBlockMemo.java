package org.polyfrost.polydium.mixin.client.perf.visuality;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

// Asked for about 1300 blocks per tick. The answer depends only on the block, the config and the block tags
@Pseudo
@Mixin(targets = "visuality.registry.ShinyBlockRegistry", remap = false)
public abstract class MixinVisualityShinyBlockMemo {
    @Unique
    private static final Reference2ObjectOpenHashMap<Block, Boolean> polydium$shiny = new Reference2ObjectOpenHashMap<>();

    @Unique
    private static long polydium$shinyTick = -1L;

    @WrapMethod(method = "isShiny", remap = false, require = 0, expect = 0)
    private static boolean polydium$memoizeShiny(BlockState state, Operation<Boolean> original) {
        // Config reloads and tag updates have no common hook, so answers live for one tick
        if (polydium$shinyTick != PerfClock.tick) {
            polydium$shiny.clear();
            polydium$shinyTick = PerfClock.tick;
        }
        Block block = state.getBlock();
        Boolean shiny = polydium$shiny.get(block);
        if (shiny == null) {
            shiny = original.call(state);
            polydium$shiny.put(block, shiny);
        }
        return shiny;
    }
}
