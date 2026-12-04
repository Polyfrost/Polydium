package org.polyfrost.polydium.client.perf;

import org.objectweb.asm.tree.ClassNode;
import org.polyfrost.polydium.compat.Mods;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class MeshTerrainMixinPlugin implements IMixinConfigPlugin {
    public static final boolean APPLY = PolydiumMixinPlugin.SODIUM_PERF && !Mods.loaded("nvidium") && !PolydiumMixinPlugin.isDisabled("MeshTerrain");
    //? if >= 26.1 && < 26.2 {
    /*
    private static final Set<String> SODIUM_09_ONLY = Set.of(
            "org.polyfrost.polydium.mesh.mixin.gl.MixinSodiumWorldRenderer",
            "org.polyfrost.polydium.mesh.mixin.sodium.MixinRenderRegionManager"
    );
    *///?}

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        //? if >= 26.1 && < 26.2 {
        /*if (PolydiumMixinPlugin.SODIUM_V08 ? SODIUM_09_ONLY.contains(mixinClassName) : mixinClassName.contains("Sodium08"))
            return false;
        *///?}
        return APPLY;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
