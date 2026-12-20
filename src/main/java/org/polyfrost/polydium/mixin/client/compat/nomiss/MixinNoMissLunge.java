package org.polyfrost.polydium.mixin.client.compat.nomiss;

//? if >= 1.21.11 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.seyit.NoMissClient", remap = false)
public abstract class MixinNoMissLunge {
    @ModifyReturnValue(method = "isEnabled", at = @At("RETURN"), remap = false, require = 0)
    private static boolean polydium$allowLunge(boolean enabled) {
        LocalPlayer player = Minecraft.getInstance().player;
        return enabled && (player == null || player.getMainHandItem().getEnchantments().keySet().stream().noneMatch(enchantment -> enchantment.is(Enchantments.LUNGE)));
    }
}
*///?}
