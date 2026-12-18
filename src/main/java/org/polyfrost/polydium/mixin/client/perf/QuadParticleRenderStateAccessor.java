package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(QuadParticleRenderState.class)
public interface QuadParticleRenderStateAccessor {
    @Accessor("particles")
    Map<Object, Object> polydium$layers();

    @Accessor("particleCount")
    int polydium$particleCount();

    @Accessor("particleCount")
    void polydium$setParticleCount(int count);
}
//?}
