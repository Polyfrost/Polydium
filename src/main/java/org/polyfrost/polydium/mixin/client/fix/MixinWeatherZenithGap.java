package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.11 {
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//?} else {
/*import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}

@Mixin(/*? if >= 1.21.11 {*/WeatherEffectRenderer/*?} else {*//*LevelRenderer*//*?}*/.class)
public class MixinWeatherZenithGap {
    @Unique
    private static final int polydium$EXTRA_HEIGHT = 56;

    //? if >= 26.2 {
    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I", ordinal = 1), index = 0)
    private int polydium$raiseNeighbourTops(int topY, @Local(index = 5) int cameraX, @Local(index = 7) int cameraZ, @Local(index = 10) int z, @Local(index = 11) int x) {
    //?} else if >= 1.21.11 {
    /*@ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(II)I", ordinal = 1), index = 0)
    private int polydium$raiseNeighbourTops(int topY, @Local(index = 6) int cameraX, @Local(index = 8) int cameraZ, @Local(index = 11) int z, @Local(index = 12) int x) {
    *///?} else {
    /*@ModifyVariable(method = "renderSnowAndRain", at = @At(value = "STORE", ordinal = 0), index = 30)
    private int polydium$raiseNeighbourTops(int topY, @Local(index = 11) int cameraX, @Local(index = 13) int cameraZ, @Local(index = 20) int z, @Local(index = 21) int x) {
    *///?}
        return Math.abs(x - cameraX) <= 1 && Math.abs(z - cameraZ) <= 1 ? topY + polydium$EXTRA_HEIGHT : topY;
    }
}
