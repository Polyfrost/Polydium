package org.polyfrost.polydium.mixin.client.compat.polytone;

//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.lightmap.LightmapsManager", remap = false)
public abstract class MixinPolytoneMissingLightmap {
    @Unique
    private static final Logger polydium$LOGGER = LogUtils.getLogger();

    @WrapOperation(
            method = "parseWithLevel",
            at = @At(value = "INVOKE", target = "Ljava/util/HashMap;isEmpty()Z", remap = false),
            remap = false, require = 0)
    private boolean polydium$skipUntextured(HashMap<?, ?> untextured, Operation<Boolean> original) {
        if (!original.call(untextured)) {
            polydium$LOGGER.error("Ignoring Polytone lightmaps with no texture: {}", untextured.keySet());
        }
        return true;
    }
}
*///?}
