package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds", remap = false)
public abstract class MixinBobbyDamagedWorlds {
    @WrapMethod(method = "readFromDisk")
    private @Nullable CompoundTag polydium$ignoreDamagedFile(Operation<CompoundTag> original) {
        try {
            return original.call();
        } catch (RuntimeException | OutOfMemoryError e) {
            LoggerFactory.getLogger("polydium/bobby").error("Failed to read Bobby's worlds.meta", e);
            return null;
        }
    }
}
