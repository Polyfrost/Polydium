package org.polyfrost.polydium.mixin.client.perf.lootbeams;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// The hash only tells Loot Beams when a stack changed. An item's default components are one shared object, so its identity stands in for hashing all of them
@Pseudo
@Mixin(targets = "com.lootbeams.LootBeamRenderer", remap = false)
public abstract class MixinLootBeamsFingerprint {
    @WrapOperation(
            // Named renderLootBeam in the 1.21.1 build
            method = {"extractRenderData", "renderLootBeam"},
            //? if >= 26.1 {
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/component/DataComponentMap;hashCode()I", remap = false),
            //?} else {
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/class_9323;hashCode()I", remap = false),
            *///?}
            remap = false, require = 0, expect = 0)
    private static int polydium$hashChangedComponents(DataComponentMap components, Operation<Integer> original, @Local ItemStack stack) {
        return System.identityHashCode(stack.getPrototype()) * 31 + stack.getComponentsPatch().hashCode();
    }
}
