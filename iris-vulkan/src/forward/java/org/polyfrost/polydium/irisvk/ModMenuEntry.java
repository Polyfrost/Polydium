package org.polyfrost.polydium.irisvk;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import org.polyfrost.polydium.iris.compat.modmenu.ModMenuIntegration;

public class ModMenuEntry extends ModMenuIntegration {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return GatePlugin.active() ? super.getModConfigScreenFactory() : parent -> null;
    }
}
