package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class MixinPlayerRendererMemo {
    @Unique
    private Entity polydium$checkedEntity;

    @Unique
    private EntityRenderer polydium$checkedRenderer;

    @WrapOperation(method = "shouldRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;"))
    private EntityRenderer polydium$rememberRenderer(EntityRenderDispatcher instance, Entity entity, Operation<EntityRenderer> original) {
        EntityRenderer renderer = original.call(instance, entity);
        this.polydium$checkedEntity = entity;
        this.polydium$checkedRenderer = renderer;
        return renderer;
    }

    @WrapOperation(method = /*? if >= 1.21.10 {*/"extractEntity"/*?} else {*//*"render"*//*?}*/, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;"))
    private EntityRenderer polydium$takeRenderer(EntityRenderDispatcher instance, Entity entity, Operation<EntityRenderer> original) {
        if (entity != this.polydium$checkedEntity)
            return original.call(instance, entity);

        EntityRenderer renderer = this.polydium$checkedRenderer;
        this.polydium$forgetRenderer(null);
        return renderer;
    }

    @Inject(method = {"prepare", /*? if >= 1.21.10 {*/"resetCamera"/*?} else {*//*"setLevel"*//*?}*/, "onResourceManagerReload"}, at = @At("HEAD"))
    private void polydium$forgetRenderer(CallbackInfo ci) {
        this.polydium$checkedEntity = null;
        this.polydium$checkedRenderer = null;
    }
}
