package org.polyfrost.polydium.mixin.client.perf;

import org.polyfrost.lint.annotations.AllowInjector;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.SyncedDataCopy;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(value = Entity.class, priority = 999)
public abstract class MixinEntitySyncedDataCopy implements SyncedDataCopy {
    @Unique
    private static final boolean polydium$STORED = !PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.perf.MixinSyncedDataStore");

    @Shadow
    @Final
    protected static EntityDataAccessor<Byte> DATA_SHARED_FLAGS_ID;
    @Shadow
    @Final
    private static EntityDataAccessor<Optional<Component>> DATA_CUSTOM_NAME;
    @Shadow
    @Final
    private static EntityDataAccessor<Boolean> DATA_CUSTOM_NAME_VISIBLE;

    @Unique
    private byte polydium$sharedFlags;
    @Unique
    private Optional<?> polydium$customName = Optional.empty();
    @Unique
    private boolean polydium$customNameVisible;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Override
    public void polydium$storeSyncedValue(EntityDataAccessor<?> accessor, Object value) {
        if (accessor == DATA_SHARED_FLAGS_ID)
            this.polydium$sharedFlags = (Byte) value;
        else
            if (accessor == DATA_CUSTOM_NAME)
                this.polydium$customName = (Optional<?>) value;
            else
                if (accessor == DATA_CUSTOM_NAME_VISIBLE)
                    this.polydium$customNameVisible = (Boolean) value;
    }

    @Unique
    private static boolean polydium$copies() {
        return polydium$STORED && PolydiumToggles.syncedDataCopies;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = {"getSharedFlag", "getCustomName", "hasCustomName", "isCustomNameVisible"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/network/syncher/SynchedEntityData;get(Lnet/minecraft/network/syncher/EntityDataAccessor;)Ljava/lang/Object;"))
    private Object polydium$readCopy(SynchedEntityData data, EntityDataAccessor<?> accessor, Operation<Object> original) {
        if (polydium$copies()) {
            if (accessor == DATA_SHARED_FLAGS_ID)
                return this.polydium$sharedFlags;
            if (accessor == DATA_CUSTOM_NAME)
                return this.polydium$customName;
            if (accessor == DATA_CUSTOM_NAME_VISIBLE)
                return this.polydium$customNameVisible;
        }
        return original.call(data, accessor);
    }
}
