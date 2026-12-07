package org.polyfrost.polydium.irisvk;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.polyfrost.polydium.iris.compat.sodium.SodiumMixinPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Turns every polydium-iris mixin off unless Iris is installed and the game starts on Vulkan.
 */
public class GatePlugin implements IMixinConfigPlugin {
    private static final SodiumMixinPlugin SODIUM = new SodiumMixinPlugin();
    private static Boolean active;

    /**
     * Read lazily: Polydium may still rewrite options.txt in its own mixin plugin's onLoad,
     * and every onLoad runs before the first shouldApplyMixin.
     */
    public static boolean active() {
        if (active == null)
            active = FabricLoader.getInstance().isModLoaded("iris") && vulkanSelected();
        return active;
    }

    // Same parse as stock Iris's IrisMixinPlugin: key before the first ':', value contains "vulkan"
    private static boolean vulkanSelected() {
        try {
            for (String line : Files.readAllLines(FabricLoader.getInstance().getGameDir().resolve("options.txt"))) {
                int colon = line.indexOf(':');
                if (colon >= 0 && line.substring(0, colon).equals("preferredGraphicsBackend"))
                    return line.substring(colon + 1).toLowerCase(Locale.ROOT).contains("vulkan");
            }
        } catch (IOException ignored) {
        }
        return false;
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
        // sync.sh replaces Iris's own config plugins with this one, so their checks run here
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
