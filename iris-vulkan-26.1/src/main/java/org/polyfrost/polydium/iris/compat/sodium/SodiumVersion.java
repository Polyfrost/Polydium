package org.polyfrost.polydium.iris.compat.sodium;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.VersionParsingException;

public final class SodiumVersion {
	public static final boolean AT_LEAST_0_9_3 = detect();

	private SodiumVersion() {
	}

	private static boolean detect() {
		var sodium = FabricLoader.getInstance().getModContainer("sodium");

		if (sodium.isEmpty()) {
			return true;
		}

		try {
			return sodium.get().getMetadata().getVersion().compareTo(SemanticVersion.parse("0.9.3")) >= 0;
		} catch (VersionParsingException e) {
			throw new IllegalStateException(e);
		}
	}
}
