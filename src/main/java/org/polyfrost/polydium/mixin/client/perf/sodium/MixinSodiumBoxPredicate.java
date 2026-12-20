package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.1 {
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = RenderSectionManager.class, remap = false)
public abstract class MixinSodiumBoxPredicate {
    @Unique
    private final SectionTree.NotInTreePredicate polydium$isSectionEmpty = (x, y, z) -> this.isSectionEmpty(x, y, z);

    @Shadow
    private boolean isSectionEmpty(int x, int y, int z) {
        throw new AssertionError();
    }

    @ModifyArg(method = "isBoxVisible(DDDDDD)Z", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/occlusion/SectionTree;isBoxVisible(DDDDDDLnet/caffeinemc/mods/sodium/client/render/chunk/occlusion/SectionTree$NotInTreePredicate;)Z"), index = 6)
    private SectionTree.NotInTreePredicate polydium$sharedPredicate(SectionTree.NotInTreePredicate perCall) {
        return this.polydium$isSectionEmpty;
    }
}
//?}
