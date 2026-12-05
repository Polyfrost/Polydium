package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >= 1.21.8 {
import net.minecraft.client.renderer.fog.environment.AirBasedFogEnvironment;
//?} else {
/^import net.minecraft.client.renderer.FogRenderer;
^///?}
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.polyfrost.polydium.client.perf.BiomeColorMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 1.21.8 {
@Mixin(AirBasedFogEnvironment.class)
//?} else {
/^@Mixin(FogRenderer.class)
^///?}
public abstract class MixinFogColorMemo {
    //? if >= 1.21.8 {
    @WrapOperation(
            method = "getBaseColor",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 polydium$memoFogSample(Vec3 pos, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original, @Local(argsOnly = true) ClientLevel level) {
        return polydium$sample(pos, fetcher, original, level);
    }
    //?} else if >= 1.21.4 {
    /^@WrapOperation(
            method = "computeFogColor",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;")
    )
    private static Vec3 polydium$memoFogSample(Vec3 pos, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original, @Local(argsOnly = true) ClientLevel level) {
        return polydium$sample(pos, fetcher, original, level);
    }
    ^///?} else {
    /^@WrapOperation(
            method = "setupColor",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;")
    )
    private static Vec3 polydium$memoFogSample(Vec3 pos, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original, @Local(argsOnly = true) ClientLevel level) {
        return polydium$sample(pos, fetcher, original, level);
    }
    ^///?}

    @Unique
    private static Vec3 polydium$sample(Vec3 pos, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original, ClientLevel level) {
        Vec3 cached = BiomeColorMemo.FOG.get(level, pos);
        return cached != null ? cached : BiomeColorMemo.FOG.put(level, pos, original.call(pos, fetcher));
    }
}
*///?}
