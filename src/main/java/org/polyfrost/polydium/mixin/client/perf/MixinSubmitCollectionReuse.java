package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >= 26.3
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(SubmitNodeStorage.class)
public class MixinSubmitCollectionReuse {
    // Nearly every submit goes to order 0.
    @Unique
    private SubmitNodeCollection polydium$orderZero;

    @WrapMethod(method = "order")
    private SubmitNodeCollection polydium$rememberOrderZero(int order, Operation<SubmitNodeCollection> original) {
        if (order != 0) {
            return original.call(order);
        }
        SubmitNodeCollection collection = this.polydium$orderZero;
        if (collection == null) {
            this.polydium$orderZero = collection = original.call(order);
        }
        return collection;
    }

    @WrapOperation(
        method = /*? if >= 26.2 {*/"drainPhases"/*?} else {*//*"endFrame"*//*?}*/,
        at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/ObjectCollection;removeIf(Ljava/util/function/Predicate;)Z")
    )
    private boolean polydium$drainWithoutRemoving(ObjectCollection<SubmitNodeCollection> collections, Predicate<SubmitNodeCollection> drain, Operation<Boolean> original) {
        if (collections.size() > 64) {
            this.polydium$orderZero = null;
            return original.call(collections, drain);
        }
        for (SubmitNodeCollection collection : collections) {
            drain.test(collection);
        }
        return false;
    }

    // Xaero's Minimap and BetterBlockEntities remove collections through this map.
    @Inject(method = "getSubmitsPerOrder", at = @At("HEAD"))
    private void polydium$forgetBeforeEdits(CallbackInfoReturnable<?> cir) {
        this.polydium$orderZero = null;
    }

    //? if >= 26.3 {
    @Inject(method = "setUseImprovedTransparency", at = @At("RETURN"))
    private void polydium$forgetOrderZero(boolean useImprovedTransparency, CallbackInfo ci) {
        this.polydium$orderZero = null;
    }
    //?}
}
//?}
