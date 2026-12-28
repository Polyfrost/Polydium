package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if < 26.2 {
/*import net.caffeinemc.mods.sodium.client.gl.shader.GlProgram;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = GlProgram.Builder.class, remap = false)
public interface GlProgramBuilderAccessor {
    @Accessor("program")
    int polydium$program();
}
*///?}
