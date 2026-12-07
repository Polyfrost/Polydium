package org.polyfrost.polydium.iris.mixinterface;

import org.polyfrost.polydium.iris.pathways.SkinRenderType.Transparency;
import org.jetbrains.annotations.Nullable;

// for stupid player skin fix
public interface AbstractTextureExtended {
	@Nullable Transparency iris$getTransparency();

	void iris$setTransparency(@Nullable Transparency transparency);
}
