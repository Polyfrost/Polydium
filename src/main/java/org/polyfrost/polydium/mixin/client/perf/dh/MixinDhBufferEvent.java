package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.polyfrost.polydium.client.perf.DhBufferEventListeners;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = {
        //? if >= 1.21.11
        "com.seibel.distanthorizons.common.render.blaze.BlazeDhTerrainRenderer",
        "com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram"
}, remap = false)
public abstract class MixinDhBufferEvent {
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/methods/events/abstractEvents/DhApiBeforeBufferRenderEvent$EventParam;update(Lcom/seibel/distanthorizons/api/methods/events/sharedParameterObjects/DhApiRenderParam;Lcom/seibel/distanthorizons/api/objects/math/DhApiVec3f;)V"), remap = false, require = 0, expect = 0)
    private boolean polydium$fillHeardEvent(@Coerce Object event, @Coerce Object renderParam, @Coerce Object modelOffset) {
        return DhBufferEventListeners.mayExist();
    }

    // The first call in this method fires the render pass event.
    @WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/coreapi/DependencyInjection/ApiEventInjector;fireAllEvents(Ljava/lang/Class;Ljava/lang/Object;)Z", ordinal = 1), remap = false, require = 0, expect = 0)
    private boolean polydium$fireHeardEvent(@Coerce Object injector, Class<?> event, Object param) {
        return DhBufferEventListeners.mayExist();
    }
}
