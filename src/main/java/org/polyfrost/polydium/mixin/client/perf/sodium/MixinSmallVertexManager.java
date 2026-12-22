package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.3 {
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import org.polyfrost.polydium.client.perf.SmallTerrainVertex;
import org.polyfrost.polydium.client.perf.SmallTerrainVertexType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Iris replaces both arguments, so these have to be applied after Iris
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false, priority = 1500)
public abstract class MixinSmallVertexManager {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/DefaultChunkRenderer;<init>(Lnet/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkVertexType;)V"), require = 0, expect = 0)
    private ChunkVertexType polydium$smallVertexRenderer(ChunkVertexType type) {
        SmallTerrainVertex.hooked(SmallTerrainVertex.HOOK_CHUNK_RENDERER);
        return SmallTerrainVertexType.select(type);
    }

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/executor/ChunkBuilder;<init>(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/caffeinemc/mods/sodium/client/render/chunk/vertex/format/ChunkVertexType;)V"), index = 1, require = 0, expect = 0)
    private ChunkVertexType polydium$smallVertexBuilder(ChunkVertexType type) {
        SmallTerrainVertex.hooked(SmallTerrainVertex.HOOK_CHUNK_BUILDER);
        return SmallTerrainVertexType.select(type);
    }
}
//?}
