package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.johni0702.minecraft.bobby.util.RegionPos;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.nio.file.Path;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$RegionLoadingJob", remap = false)
public abstract class MixinBobbyDamagedRegion {
    // For a region without a metadata file, Bobby looks at the saved chunks themselves
    @Coerce
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lde/johni0702/minecraft/bobby/Worlds$Region;read"))
    private Object polydium$treatDamagedAsMissing(Path file, RegionPos pos, Operation<Object> original) {
        try {
            return original.call(file, pos);
        } catch (Exception | OutOfMemoryError e) {
            LoggerFactory.getLogger("polydium/bobby").error("Failed to read {}, checking the region's saved chunks instead", file, e);
            return original.call(file.resolveSibling(file.getFileName() + ".missing"), pos);
        }
    }
}
