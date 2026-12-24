package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.Entity;

public final class EntityStateReuse {
    private static boolean active;
    private static int pass;

    private EntityStateReuse() {
    }

    public interface Holder {
        EntityRenderState polydium$reusedState();

        Object polydium$reusedStateOwner();

        int polydium$reusedStatePass();

        void polydium$setReusedState(EntityRenderState state, Object owner, int pass);

        Object polydium$etfState();

        void polydium$setEtfState(Object state);

        byte polydium$etfIdleKind();

        void polydium$setEtfIdleKind(byte kind);
    }

    public static void begin() {
        if (RenderSystem.isOnRenderThread()) {
            active = true;
            pass++;
            EtfStateReuse.install();
            EtfIdle.begin();
        }
    }

    public static void end() {
        active = false;
        EtfStateReuse.clear();
    }

    public static EntityRenderState create(EntityRenderer<?, ?> renderer, Entity entity, Operation<EntityRenderState> original) {
        if (!active || !RenderSystem.isOnRenderThread()) {
            return original.call(renderer);
        }
        Holder holder = (Holder) entity;
        EtfStateReuse.expectIdle(EtfIdle.skips(entity, holder) ? entity : null);
        EntityRenderState state = holder.polydium$reusedState();
        if (state != null && holder.polydium$reusedStateOwner() == renderer && holder.polydium$reusedStatePass() != pass) {
            holder.polydium$setReusedState(state, renderer, pass);
            ((FabricRenderState) state).clearExtraData();
            state.distanceToCameraSq = 0.0;
            state.nameTag = null;
            state.nameTagAttachment = null;
            //? if >= 26.1 {
            state.scoreText = null;
            //?}
            EtfStateReuse.expect(entity, true);
            return state;
        }
        state = original.call(renderer);
        Class<?> cls = state.getClass();
        // Exact classes only: a state can be reused when its renderer rewrites every field on each extract
        if (cls == SlimeRenderState.class || cls == SheepRenderState.class || cls == VillagerRenderState.class
                || cls == ItemEntityRenderState.class || cls == ArmorStandRenderState.class) {
            holder.polydium$setReusedState(state, renderer, pass);
            EtfStateReuse.expect(entity, false);
        }
        return state;
    }
}
//?}
