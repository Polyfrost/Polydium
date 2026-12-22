package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import org.polyfrost.polydium.client.perf.SmallTerrainVertex;
import org.polyfrost.polydium.client.perf.SmallTerrainVertexType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Iris overwrites this method, so it has to be applied after Iris
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats", remap = false, priority = 1500)
public abstract class MixinSmallVertexFormats {
    @ModifyReturnValue(method = "getCurrent", at = @At("RETURN"), require = 0, expect = 0)
    private static ChunkVertexType polydium$smallVertex(ChunkVertexType type) {
        SmallTerrainVertex.hooked(SmallTerrainVertex.HOOK_FORMAT);
        return SmallTerrainVertexType.select(type);
    }
}
//?}
