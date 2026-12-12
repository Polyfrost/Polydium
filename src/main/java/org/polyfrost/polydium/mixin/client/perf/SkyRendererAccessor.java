package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 && < 26.4 {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SkyRenderer.class)
public interface SkyRendererAccessor {
    @Accessor("renderTarget")
    RenderTarget polydium$renderTarget();
}
*///?}
