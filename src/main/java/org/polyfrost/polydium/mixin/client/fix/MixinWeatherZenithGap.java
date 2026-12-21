package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Rain and snow columns end {@code weatherRadius} blocks above the camera, and the camera's own column has a NaN
 * size, so looking straight up shows a square with no rain framed by the top edges of the 8 neighbouring columns.
 * Those columns are 0.5-1.5 blocks away, so raising their tops to 64 blocks shrinks the gap to about a degree;
 * every other view ray still hits them below their old top.
 */
@Mixin(WeatherEffectRenderer.class)
public class MixinWeatherZenithGap {
    @WrapOperation(method = "extractRenderState", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WeatherEffectRenderer;createRainColumnInstance(Lnet/minecraft/util/RandomSource;JIIIIIF)Lnet/minecraft/client/renderer/WeatherEffectRenderer$ColumnInstance;"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/WeatherEffectRenderer;createSnowColumnInstance(Lnet/minecraft/util/RandomSource;JIIIIIF)Lnet/minecraft/client/renderer/WeatherEffectRenderer$ColumnInstance;")
    })
    private WeatherEffectRenderer.ColumnInstance polydium$raiseNeighbourTops(
            WeatherEffectRenderer instance, RandomSource random, long ticks, int x, int bottomY, int topY, int z, int lightCoords, float partialTicks,
            Operation<WeatherEffectRenderer.ColumnInstance> original,
            ClientLevel level, float levelPartialTicks, Vec3 cameraPos, WeatherRenderState renderState
    ) {
        if (Math.abs(x - Mth.floor(cameraPos.x)) <= 1 && Math.abs(z - Mth.floor(cameraPos.z)) <= 1) {
            topY = Math.max(topY, Mth.floor(cameraPos.y) + 64);
        }
        return original.call(instance, random, ticks, x, bottomY, topY, z, lightCoords, partialTicks);
    }
}
//?}
