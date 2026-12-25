package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.client.perf.EntityStateReuse;
import org.polyfrost.polydium.client.perf.EtfIdle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class MixinEntityStateReuse {
    @WrapOperation(
            method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;createRenderState()Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"),
            require = 0
    )
    private EntityRenderState polydium$reusedState(EntityRenderer<?, ?> renderer, Operation<EntityRenderState> original, Entity entity) {
        return EntityStateReuse.create(renderer, entity, original);
    }

    @ModifyReturnValue(
            method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At("RETURN"),
            require = 0
    )
    private EntityRenderState polydium$stripIdleEtfState(EntityRenderState state) {
        EtfIdle.strip(state);
        return state;
    }
}
//?}
