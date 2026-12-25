package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.10 {
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.perf.EntityStateHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public class MixinEntityStateHolder implements EntityStateHolder {
    @Unique
    private @Nullable EntityRenderState polydium$reusedState;
    @Unique
    private @Nullable Object polydium$reusedStateOwner;
    @Unique
    private int polydium$reusedStatePass;
    @Unique
    private @Nullable Object polydium$etfState;
    @Unique
    private byte polydium$etfIdleKind;

    @Override
    public @Nullable EntityRenderState polydium$reusedState() {
        return this.polydium$reusedState;
    }

    @Override
    public @Nullable Object polydium$reusedStateOwner() {
        return this.polydium$reusedStateOwner;
    }

    @Override
    public int polydium$reusedStatePass() {
        return this.polydium$reusedStatePass;
    }

    @Override
    public void polydium$setReusedState(EntityRenderState state, Object owner, int pass) {
        this.polydium$reusedState = state;
        this.polydium$reusedStateOwner = owner;
        this.polydium$reusedStatePass = pass;
    }

    @Override
    public @Nullable Object polydium$etfState() {
        return this.polydium$etfState;
    }

    @Override
    public void polydium$setEtfState(@Nullable Object state) {
        this.polydium$etfState = state;
    }

    @Override
    public byte polydium$etfIdleKind() {
        return this.polydium$etfIdleKind;
    }

    @Override
    public void polydium$setEtfIdleKind(byte kind) {
        this.polydium$etfIdleKind = kind;
    }
}
//?}
