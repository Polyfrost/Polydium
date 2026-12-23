package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.11 && < 26.2 {
/*import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniform", remap = false)
public interface GlUniformIndexAccessor {
    @Accessor(value = "index", remap = false)
    int polydium$index();
}
*///?}
