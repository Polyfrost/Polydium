package org.polyfrost.polydium.iris.mixin;

import net.caffeinemc.mods.sodium.client.services.PlatformRuntimeInformation;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(DebugScreenEntryList.class)
public class MixinDebugScreenEntriesList {
	@Shadow
	private Map<Identifier, DebugScreenEntryStatus> allStatuses;


	@Inject(method = "rebuildCurrentList", at = @At("HEAD"))
	private void injectSodiumSettings(CallbackInfo ci) {
		if (!this.allStatuses.containsKey(Identifier.fromNamespaceAndPath("polydium_iris", "iris"))) {
			this.allStatuses.put(Identifier.fromNamespaceAndPath("polydium_iris", "iris"), DebugScreenEntryStatus.IN_OVERLAY);
		}

		if (PlatformRuntimeInformation.getInstance().isDevelopmentEnvironment() && !this.allStatuses.containsKey(
			Identifier.fromNamespaceAndPath("polydium_iris", "debug"))) {
			this.allStatuses.put(Identifier.fromNamespaceAndPath("polydium_iris", "debug"), DebugScreenEntryStatus.IN_OVERLAY);
		}
	}
}

