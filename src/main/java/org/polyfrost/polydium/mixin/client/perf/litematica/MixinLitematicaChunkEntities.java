package org.polyfrost.polydium.mixin.client.perf.litematica;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.entity.EntityAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

//? if < 26.1
//import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
//? if >= 26.1
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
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
    private ConcurrentHashMap<Integer, ? extends EntityAccess> entityMap;

    @WrapOperation(method = "getAllByChunk", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;", remap = false), remap = false, require = 0, expect = 0)
    private Stream<?> polydium$lookUpChunkEntities(Stream<?> allEntities, Predicate<?> inChunkFilter, Operation<Stream<?>> original, @Local /*? if >= 26.1 {*/CopyOnWriteArrayList/*?} else {*//*List*//*?}*/<UUID> inChunk) {
        // Litematica's own get(UUID) throws when its worker thread removes the entity during the call
        return inChunk.stream().map(uuid -> {
            Integer id = this.uuidMap.get(uuid);
            EntityAccess entity = id == null ? null : this.entityMap.get(id);
            return entity != null && entity.getUUID().equals(uuid) ? entity : null;
        }).filter(Objects::nonNull);
    }
}
