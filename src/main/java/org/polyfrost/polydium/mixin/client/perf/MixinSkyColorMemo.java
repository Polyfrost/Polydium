package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.polyfrost.polydium.client.perf.BiomeColorMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
public abstract class MixinSkyColorMemo {
    @WrapOperation(
            method = "getSkyColor",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 polydium$memoSkySample(Vec3 pos, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original) {
        ClientLevel level = (ClientLevel) (Object) this;
        Vec3 cached = BiomeColorMemo.SKY.get(level, pos);
        return cached != null ? cached : BiomeColorMemo.SKY.put(level, pos, original.call(pos, fetcher));
    }
}
*///?}
