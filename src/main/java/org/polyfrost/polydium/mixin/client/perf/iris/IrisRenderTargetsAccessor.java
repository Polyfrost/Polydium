package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import net.irisshaders.iris.shaderpack.properties.PackDirectives;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.RenderTargets", remap = false)
public interface IrisRenderTargetsAccessor {
    @Accessor("packDirectives")
    PackDirectives polydium$packDirectives();
}
*///?}
