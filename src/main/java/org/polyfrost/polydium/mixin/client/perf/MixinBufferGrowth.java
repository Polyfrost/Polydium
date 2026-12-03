package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >= 1.21.1 {
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
//?} else {
/*import com.mojang.blaze3d.vertex.BufferBuilder;
import java.nio.ByteBuffer;
*///?}
import org.polyfrost.polydium.client.perf.BufferGrowth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 1.21.1 {
@Mixin(ByteBufferBuilder.class)
//?} else
/*@Mixin(BufferBuilder.class)*/
public abstract class MixinBufferGrowth {
    //? if >= 1.21.8 {
    @Shadow
    private long capacity;

    @ModifyExpressionValue(method = "ensureCapacity", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(JJ)J"))
    private long polydium$geometricGrowth(long growth) {
        return BufferGrowth.growth(this.capacity, growth);
    }
    //?} else if >= 1.21.1 {
    /*@Shadow
    private int capacity;

    @ModifyExpressionValue(method = "ensureCapacity", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I"))
    private int polydium$geometricGrowth(int growth) {
        return BufferGrowth.growth(this.capacity, growth);
    }
    *///?} else {
    /*@Shadow
    private ByteBuffer buffer;

    @ModifyExpressionValue(method = "ensureCapacity", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;roundUp(I)I"))
    private int polydium$geometricGrowth(int growth) {
        return BufferGrowth.growth(this.buffer.capacity(), growth);
    }
    *///?}
}
