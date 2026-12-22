package org.polyfrost.polydium.mixin.client.perf.litematica;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

// Litematica filters every schematic entity for each chunk, but it already has the ids of the entities in that chunk
@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.world.SchematicEntityLookup", remap = false)
public abstract class MixinLitematicaChunkEntities {
    @Shadow
    @Final
    private ConcurrentHashMap<UUID, Integer> uuidMap;
    @Shadow
    @Final
    private ConcurrentHashMap<Integer, ?> entityMap;

    @WrapOperation(method = "getAllByChunk", at = @At(value = "INVOKE", target = "Ljava/util/Collection;stream()Ljava/util/stream/Stream;", remap = false), remap = false, require = 0, expect = 0)
    private Stream<?> polydium$lookUpChunkEntities(Collection<?> allEntities, Operation<Stream<?>> original, @Local CopyOnWriteArrayList<UUID> inChunk) {
        // Litematica's own get(UUID) throws when its worker thread removes the entity during the call
        return inChunk.stream().map(this.uuidMap::get).filter(Objects::nonNull).<Object>map(this.entityMap::get).filter(Objects::nonNull);
    }
}
