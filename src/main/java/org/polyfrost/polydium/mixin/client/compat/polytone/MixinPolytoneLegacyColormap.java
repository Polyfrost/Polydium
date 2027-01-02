package org.polyfrost.polydium.mixin.client.compat.polytone;

//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.logging.LogUtils;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.PolytoneMissingColormaps;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

// The sky and fog colormaps of OptiFine and Colormatic packs skip the checks for Polytone's own files.
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.common.LegacyHelper", remap = false)
public abstract class MixinPolytoneLegacyColormap {
    @Unique
    private static final Logger polydium$LOGGER = LogUtils.getLogger();

    @WrapMethod(method = "fillConvertedColormap", remap = false, require = 0)
    private static void polydium$keepUnfilled(Map<?, ?> textures, Identifier id, Object colormap, Operation<Void> original) {
        try {
            original.call(textures, id, colormap);
        } catch (IllegalStateException e) {
            polydium$LOGGER.error("Polytone file {} is missing a texture: {}", id, e.getMessage());
            PolytoneMissingColormaps.add(colormap);
        }
    }
}
*///?}
