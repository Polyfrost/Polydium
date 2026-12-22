package org.polyfrost.polydium.mixin.client.perf.litematica;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.entity.LevelEntityGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

// Litematica filters every schematic entity for each chunk, but it already has the ids of the entities in that chunk
@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.world.SchematicEntityLookup", remap = false)
public abstract class MixinLitematicaChunkEntities {
    @WrapOperation(method = "getAllByChunk", at = @At(value = "INVOKE", target = "Ljava/util/Collection;stream()Ljava/util/stream/Stream;", remap = false), remap = false, require = 0, expect = 0)
    private Stream<?> polydium$lookUpChunkEntities(Collection<?> allEntities, Operation<Stream<?>> original, @Local CopyOnWriteArrayList<UUID> inChunk) {
        LevelEntityGetter<?> lookup = (LevelEntityGetter<?>) this;
        return inChunk.stream().<Object>map(uuid -> lookup.get(uuid)).filter(Objects::nonNull);
    }
}
