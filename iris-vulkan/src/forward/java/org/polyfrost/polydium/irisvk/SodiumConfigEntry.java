package org.polyfrost.polydium.irisvk;

import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import org.polyfrost.polydium.iris.compat.sodium.config.IrisConfig;

public class SodiumConfigEntry extends IrisConfig {
    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        if (GatePlugin.active())
            super.registerConfigLate(builder);
    }
}
