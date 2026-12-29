package org.polyfrost.polydium.irisvk;

import org.polyfrost.polydium.iris.compat.dh.DHMixinConfigPlugin;

public class DhGatePlugin extends DHMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return GatePlugin.active() && super.shouldApplyMixin(targetClassName, mixinClassName);
    }
}
