package org.polyfrost.polydium.irisvk;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.polyfrost.polydium.iris.compat.sodium.SodiumMixinPlugin;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class GatePlugin implements IMixinConfigPlugin {
    private static final SodiumMixinPlugin SODIUM = new SodiumMixinPlugin();
    private static final String IRIS_EXTRA_MIXINS = "org.polyfrost.polydium.irisvk.mixin.irisextra.";

    public static boolean active() {
        return IrisVulkanGate.portRuns();
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.startsWith(IRIS_EXTRA_MIXINS) && !FabricLoader.getInstance().isModLoaded("irisextra")) return false;
        return active() && SODIUM.shouldApplyMixin(targetClassName, mixinClassName);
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
