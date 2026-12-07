package org.polyfrost.polydium.iris.gui.debug;

import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.gui.option.IrisVideoSettings;
import org.polyfrost.polydium.iris.shadows.ShadowRenderer;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public class IrisDebugEntry implements DebugScreenEntry {
	@Override
	public void display(DebugScreenDisplayer debugScreenDisplayer, @Nullable Level level, @Nullable LevelChunk levelChunk,
		@Nullable LevelChunk levelChunk2) {
		debugScreenDisplayer.addToGroup(Identifier.fromNamespaceAndPath("polydium_iris", "name"),
			"[" + Iris.MODNAME + "] Version: " + Iris.getFormattedVersion());

		if (Iris.getIrisConfig().areShadersEnabled()) {
			debugScreenDisplayer.addToGroup(Identifier.fromNamespaceAndPath("polydium_iris", "name"),
				"[" + Iris.MODNAME + "] Shaderpack: " + Iris.getCurrentPackName() + (Iris.isFallback() ? " (fallback)" : ""));
			Iris.getCurrentPack().ifPresent(pack -> debugScreenDisplayer.addToGroup(Identifier.fromNamespaceAndPath("polydium_iris", "name"),
				"[" + Iris.MODNAME + "] " + pack.getProfileInfo()));
			debugScreenDisplayer.addToGroup(Identifier.fromNamespaceAndPath("polydium_iris", "name"),
				"[" + Iris.MODNAME + "] Color space: " + IrisVideoSettings.colorSpace.name());
			boolean wasRenderingShadows = ShadowRenderer.ACTIVE;
			ShadowRenderer.ACTIVE = true;
			try {
				if (level != null) {
					debugScreenDisplayer.addToGroup(Identifier.fromNamespaceAndPath("polydium_iris", "name"),
						"[" + Iris.MODNAME + "] Shadows: " + SodiumWorldRenderer.instance().getChunksDebugString());
				}
			} finally {
				ShadowRenderer.ACTIVE = wasRenderingShadows;
			}
		} else {
			debugScreenDisplayer.addToGroup(Identifier.fromNamespaceAndPath("polydium_iris", "name"), "[" + Iris.MODNAME + "] Shaders are disabled");
		}

		//messages.add(3, "Direct Buffers: +" + iris$humanReadableByteCountBin(iris$directPool.getMemoryUsed()));

	}
}
