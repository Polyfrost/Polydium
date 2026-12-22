package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
//?} else {
/*import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}

@Mixin(/*? if >= 1.21.11 {*/WeatherEffectRenderer/*?} else {*//*LevelRenderer*//*?}*/.class)
public class MixinWeatherZenithGap {
    @Unique
    private static final int polydium$EXTRA_HEIGHT = 56;

    //? if >= 1.21.11 {
    @WrapOperation(method = "extractRenderState", at = {
            //~ if >= 26.2 'RandomSource;IIIIIIF' -> 'RandomSource;JIIIIIF'
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WeatherEffectRenderer;createRainColumnInstance(Lnet/minecraft/util/RandomSource;JIIIIIF)Lnet/minecraft/client/renderer/WeatherEffectRenderer$ColumnInstance;"),
            //~ if >= 26.2 'RandomSource;IIIIIIF' -> 'RandomSource;JIIIIIF'
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WeatherEffectRenderer;createSnowColumnInstance(Lnet/minecraft/util/RandomSource;JIIIIIF)Lnet/minecraft/client/renderer/WeatherEffectRenderer$ColumnInstance;")
    })
    private WeatherEffectRenderer.ColumnInstance polydium$raiseNeighbourTops(
            //~ if >= 26.2 'int ticks' -> 'long ticks'
            WeatherEffectRenderer instance, RandomSource random, long ticks, int x, int bottomY, int topY, int z, int lightCoords, float partialTicks,
            Operation<WeatherEffectRenderer.ColumnInstance> original, @Local(argsOnly = true) Vec3 cameraPos
    ) {
        if (Math.abs(x - Mth.floor(cameraPos.x)) <= 1 && Math.abs(z - Mth.floor(cameraPos.z)) <= 1) {
            topY += polydium$EXTRA_HEIGHT;
        }
        return original.call(instance, random, ticks, x, bottomY, topY, z, lightCoords, partialTicks);
    }
    //?} else {
    /*@ModifyVariable(method = "renderSnowAndRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;create(J)Lnet/minecraft/util/RandomSource;"), index = 30)
    private int polydium$raiseNeighbourTops(int topY, @Local(index = 11) int cameraX, @Local(index = 13) int cameraZ, @Local(index = 20) int z, @Local(index = 21) int x) {
        return Math.abs(x - cameraX) <= 1 && Math.abs(z - cameraZ) <= 1 ? topY + polydium$EXTRA_HEIGHT : topY;
    }
    *///?}
}
