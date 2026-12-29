package org.polyfrost.polydium.mixin.client.perf.modmenu;

//? if modmenu {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.terraformersmc.modmenu.ModMenu;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.util.mod.Mod;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ModMenu.class, remap = false)
public class MixinModMenuUpdateBadge {
    @WrapOperation(method = "areModUpdatesAvailable", require = 0, at = @At(value = "INVOKE", target = "Lcom/terraformersmc/modmenu/ModMenu;getConfigScreenFactory(Ljava/lang/String;)Lcom/terraformersmc/modmenu/api/ConfigScreenFactory;"))
    private static @Nullable ConfigScreenFactory<?> polydium$skipFactoryWithoutUpdate(String modId, Operation<ConfigScreenFactory<?>> original) {
        Mod mod = ModMenu.MODS.get(modId);
        if (mod != null && !mod.hasUpdate() && !mod.getChildHasUpdate()) return null;
        return original.call(modId);
    }
}
//?}
