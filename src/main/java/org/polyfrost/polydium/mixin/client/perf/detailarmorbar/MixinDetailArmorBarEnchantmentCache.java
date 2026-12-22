package org.polyfrost.polydium.mixin.client.perf.detailarmorbar;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.ItemStack;
import org.polyfrost.polydium.client.perf.DetailArmorBarEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.Map;

// The mod rebuilds this map for each enchantment of each armor icon, and its callers only read it
@Pseudo
@Mixin(targets = "com.redlimerl.detailab.render.ArmorBarRenderer", remap = false)
public abstract class MixinDetailArmorBarEnchantmentCache {
    @WrapMethod(method = "getEnchantments", remap = false, require = 0, expect = 0)
    private static Map<?, ?> polydium$reuseEnchantments(Iterable<ItemStack> equipment, Operation<Map<?, ?>> original) {
        int count = DetailArmorBarEnchantments.readKey(equipment);
        if (count < 0) return original.call(equipment);

        Map<?, ?> totals = DetailArmorBarEnchantments.find(count);
        if (totals == null) {
            totals = original.call(equipment);
            DetailArmorBarEnchantments.store(count, totals);
        }
        return totals;
    }
}
