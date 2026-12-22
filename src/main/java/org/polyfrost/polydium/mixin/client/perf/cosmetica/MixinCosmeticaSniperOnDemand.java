package org.polyfrost.polydium.mixin.client.perf.cosmetica;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// The mod ray traces 64 blocks on every pick, but only reads the result when its snipe key is pressed
@Pseudo
@Mixin(targets = "cc.cosmetica.cosmetica.util.Sniper", remap = false)
public abstract class MixinCosmeticaSniperOnDemand {
    @Unique
    private static final String POLYDIUM$TARGET = /*? if >= 26.1 {*/"Lcc/cosmetica/cosmetica/util/Sniper;target:Lnet/minecraft/world/entity/LivingEntity;"/*?} else {*//*"Lcc/cosmetica/cosmetica/util/Sniper;target:Lnet/minecraft/class_1309;"*//*?}*/;

    @Unique
    private static Operation<Void> polydium$update;

    @Unique
    private static float polydium$partialTick;

    @Unique
    private static LivingEntity polydium$found;

    @WrapMethod(method = "updateTargetPlayer", remap = false, require = 0, expect = 0)
    private static void polydium$deferUpdate(Minecraft minecraft, float partialTick, Operation<Void> original) {
        polydium$update = original;
        polydium$partialTick = partialTick;
    }

    // The mod's own field would keep the entity and its level alive until the next key press
    @WrapOperation(method = "updateTargetPlayer", at = @At(value = "FIELD", target = POLYDIUM$TARGET, opcode = Opcodes.PUTSTATIC, remap = false), remap = false, require = 0, expect = 0)
    private static void polydium$holdTarget(LivingEntity target, Operation<Void> original) {
        polydium$found = target;
    }

    @WrapMethod(method = "getTarget", remap = false, require = 0, expect = 0)
    private static LivingEntity polydium$updateOnRead(Operation<LivingEntity> original) {
        if (polydium$update != null) polydium$update.call(Minecraft.getInstance(), polydium$partialTick);
        LivingEntity found = polydium$found;
        polydium$found = null;
        return found != null ? found : original.call();
    }
}
