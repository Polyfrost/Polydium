package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.render.DynamicAtlasAllocator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Mixin(DynamicAtlasAllocator.class)
public class MixinDynamicAtlasAllocator {
    @Shadow
    @Final
    private Map<?, ?> usedSlotByKey;

    @Shadow
    @Final
    private List<?> slots;

    @Unique
    private boolean polydium$discards;

    @Inject(method = "getOrAllocate", at = @At("HEAD"))
    private void polydium$noteDiscard(Object key, boolean discardAfterFrame, CallbackInfoReturnable<?> cir) {
        this.polydium$discards |= discardAfterFrame;
    }

    @WrapMethod(method = "endFrame")
    private void polydium$skipWithoutDiscards(Operation<Void> original) {
        if (this.polydium$discards) {
            this.polydium$discards = false;
            original.call();
        }
    }

    @WrapMethod(method = "hasSpaceForAll")
    private boolean polydium$fitsWithoutOverlap(Set<?> keys, Operation<Boolean> original) {
        return this.usedSlotByKey.size() + keys.size() <= this.slots.size() || original.call(keys);
    }
}
//?}
