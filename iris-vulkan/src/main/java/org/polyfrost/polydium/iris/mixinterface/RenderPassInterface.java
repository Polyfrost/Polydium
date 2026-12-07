package org.polyfrost.polydium.iris.mixinterface;

import org.polyfrost.polydium.iris.backend.IrisRenderPass;

public interface RenderPassInterface {
	default IrisRenderPass iris$getIrisPass() {
		throw new UnsupportedOperationException();
	}

	default void iris$setCustomPass(CustomPass pass) {
		throw new UnsupportedOperationException();
	}

	default CustomPass iris$getCustomPass() {
		throw new UnsupportedOperationException();
	}
}
