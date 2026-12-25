package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.mojang.blaze3d.systems.RenderSystem
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState
import net.minecraft.client.renderer.entity.state.SheepRenderState
import net.minecraft.client.renderer.entity.state.SlimeRenderState
import net.minecraft.client.renderer.entity.state.VillagerRenderState
import net.minecraft.world.entity.Entity

interface EntityStateHolder {
    fun `polydium$reusedState`(): EntityRenderState? {
        throw UnsupportedOperationException()
    }

    fun `polydium$reusedStateOwner`(): Any? {
        throw UnsupportedOperationException()
    }

    fun `polydium$reusedStatePass`(): Int {
        throw UnsupportedOperationException()
    }

    fun `polydium$setReusedState`(state: EntityRenderState, owner: Any, pass: Int) {
        throw UnsupportedOperationException()
    }

    fun `polydium$etfState`(): Any? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setEtfState`(state: Any?) {
        throw UnsupportedOperationException()
    }

    fun `polydium$etfIdleKind`(): Byte {
        throw UnsupportedOperationException()
    }

    fun `polydium$setEtfIdleKind`(kind: Byte) {
        throw UnsupportedOperationException()
    }
}

object EntityStateReuse {
    private var active = false
    private var pass = 0

    @JvmStatic fun begin() {
        if (RenderSystem.isOnRenderThread()) {
            active = true
            pass++
            EtfStateReuse.install()
            EtfIdle.begin()
        }
    }

    @JvmStatic fun end() {
        active = false
        EtfStateReuse.clear()
    }

    @JvmStatic fun create(renderer: EntityRenderer<*, *>, entity: Entity, original: Operation<EntityRenderState>): EntityRenderState {
        if (!active || !RenderSystem.isOnRenderThread()) {
            return original.call(renderer)
        }
        val holder = entity
        EtfStateReuse.expectIdle(if (EtfIdle.skips(entity, holder)) entity else null)
        var state = holder.`polydium$reusedState`()
        if (state != null && holder.`polydium$reusedStateOwner`() === renderer && holder.`polydium$reusedStatePass`() != pass) {
            holder.`polydium$setReusedState`(state, renderer, pass)
            state.clearExtraData()
            state.distanceToCameraSq = 0.0
            state.nameTag = null
            state.nameTagAttachment = null
            //? if >= 26.1 {
            state.scoreText = null
            //?}
            EtfStateReuse.expect(entity, true)
            return state
        }
        state = original.call(renderer)
        val cls = state.javaClass
        // Exact classes only: a state can be reused when its renderer rewrites every field on each extract
        if (cls === SlimeRenderState::class.java || cls === SheepRenderState::class.java || cls === VillagerRenderState::class.java
            || cls === ItemEntityRenderState::class.java || cls === ArmorStandRenderState::class.java) {
            holder.`polydium$setReusedState`(state, renderer, pass)
            EtfStateReuse.expect(entity, false)
        }
        return state
    }
}
//?}
