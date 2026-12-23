package org.polyfrost.polydium.mixin.client.compat.registry;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.world.item.Item;
import org.polyfrost.polydium.compat.ServerRegistryContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.Properties.class)
public abstract class MixinSkipMissingComponent {
    @WrapOperation(method = {"delayedComponent", "delayedHolderComponent"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/component/DataComponentInitializers$Initializer;andThen(Lnet/minecraft/core/component/DataComponentInitializers$Initializer;)Lnet/minecraft/core/component/DataComponentInitializers$Initializer;"))
    private DataComponentInitializers.Initializer<Item> polydium$skipMissing(DataComponentInitializers.Initializer<Item> first, DataComponentInitializers.Initializer<Item> next, Operation<DataComponentInitializers.Initializer<Item>> original) {
        return original.call(first, ServerRegistryContext.skipMissing(next));
    }
}
//?}
