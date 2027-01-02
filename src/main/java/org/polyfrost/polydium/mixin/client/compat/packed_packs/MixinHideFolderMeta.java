package org.polyfrost.polydium.mixin.client.compat.packed_packs;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
//? if >= 1.21.11 {
import net.minecraft.resources.Identifier;
//?} else
/*import net.minecraft.resources.ResourceLocation;*/
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

// Early, so the map is still the game's own mutable one
@Mixin(value = MultiPackResourceManager.class, priority = 500)
public abstract class MixinHideFolderMeta {
    @ModifyReturnValue(method = {"listResources", "listResourceStacks"}, at = @At("RETURN"))
    private Map<?, ?> polydium$hideFolderMeta(Map<?, ?> resources) {
        resources.keySet().removeIf(id -> ((/*? if >= 1.21.11 {*/Identifier/*?} else {*//*ResourceLocation*//*?}*/) id).getPath().endsWith("packed_packs.folderpack.json"));
        return resources;
    }
}
