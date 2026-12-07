package org.polyfrost.polydium.iris.pbr.texture;

import org.jetbrains.annotations.Nullable;

public interface SpriteContentsExtension {
	@Nullable PBRSpriteHolder getPBRHolder();

	PBRSpriteHolder getOrCreatePBRHolder();
}
