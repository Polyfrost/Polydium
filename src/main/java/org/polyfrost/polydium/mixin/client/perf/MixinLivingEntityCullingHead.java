package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.5 {
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerEquipment;
import net.minecraft.world.item.ItemStack;
import org.polyfrost.polydium.client.perf.CullingHead;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntityCullingHead implements CullingHead {
    @Shadow
    @Final
    protected EntityEquipment equipment;

    @Unique
    private @Nullable ItemStack polydium$cullingHead;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$trackEquipment(CallbackInfo ci) {
        Class<?> equipmentClass = this.equipment.getClass();
        if ((equipmentClass == EntityEquipment.class || equipmentClass == PlayerEquipment.class)
                && this.equipment instanceof CullingHead.Tracker tracker && CullingHead.PLAIN_HEAD_SLOT.get(this.getClass()))
            tracker.polydium$trackFor(this);
    }

    @Override
    public @Nullable ItemStack polydium$getCullingHead() {
        return this.polydium$cullingHead;
    }

    @Override
    public void polydium$setCullingHead(ItemStack head) {
        this.polydium$cullingHead = head;
    }
}
//?}
