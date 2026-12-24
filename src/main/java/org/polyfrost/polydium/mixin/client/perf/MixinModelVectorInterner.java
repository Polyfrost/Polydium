package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.google.common.collect.Interner;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.polyfrost.polydium.client.perf.VectorInterner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = /*? if >= 26.1 {*/"net.minecraft.client.resources.model.ModelBakery$InternerImpl"/*?} else {*//*"net.minecraft.client.resources.model.ModelBakery$PartCacheImpl"*//*?}*/)
public abstract class MixinModelVectorInterner {
    @Unique
    private final VectorInterner polydium$vectors = new VectorInterner();

    @WrapOperation(method = "vector", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Interner;intern(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object polydium$inline$internVector(Interner<Object> interner, Object vector, Operation<Object> original) {
        if (vector.getClass() != Vector3f.class) return original.call(interner, vector);
        return polydium$vectors.intern((Vector3fc) vector);
    }
}
//?}
