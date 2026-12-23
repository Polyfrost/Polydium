package org.polyfrost.polydium.mixin.client.compat.registry;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.multiplayer.RegistryDataCollector;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import org.polyfrost.polydium.compat.ServerRegistryContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RegistryDataCollector.class)
public abstract class MixinServerRegistryContext {
    @WrapOperation(method = "updateComponents", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/component/DataComponentInitializers;build(Lnet/minecraft/core/HolderLookup$Provider;)Ljava/util/List;"))
    private static List<DataComponentInitializers.PendingComponents<?>> polydium$markServerRegistries(DataComponentInitializers initializers, HolderLookup.Provider context, Operation<List<DataComponentInitializers.PendingComponents<?>>> original, @Local(argsOnly = true) boolean remoteServer) {
        return original.call(initializers, remoteServer ? new ServerRegistryContext(context) : context);
    }
}
//?}
