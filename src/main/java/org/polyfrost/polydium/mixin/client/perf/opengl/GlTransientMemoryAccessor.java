package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = /*? if >= 26.3 {*/"com.mojang.renderpearl.backend.opengl.GlTransientMemory"/*?} else {*//*"com.mojang.blaze3d.opengl.GlTransientMemory"*//*?}*/)
public interface GlTransientMemoryAccessor {
    @Accessor("dsa")
    DirectStateAccess polydium$dsa();
}
//?}
