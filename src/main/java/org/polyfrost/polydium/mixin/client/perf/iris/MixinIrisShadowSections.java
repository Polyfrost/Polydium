package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 1.21.11 && < 26.3 {
/*import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.EnumMap;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
public abstract class MixinIrisShadowSections {
    @ModifyArg(method = "renderShadows", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;<init>(Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/EnumMap;I[Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", remap = true), index = 1, require = 0)
    private EnumMap<?, ?> polydium$emptyShadowSections(EnumMap<?, ?> draws) {
        return draws != null ? draws : new EnumMap<>(ChunkSectionLayer.class);
    }
}
*///?} else {
public abstract class MixinIrisShadowSections {
}
//?}
