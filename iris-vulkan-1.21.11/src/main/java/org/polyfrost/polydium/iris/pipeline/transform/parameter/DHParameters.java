package org.polyfrost.polydium.iris.pipeline.transform.parameter;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import org.polyfrost.polydium.iris.gl.texture.TextureType;
import org.polyfrost.polydium.iris.helpers.Tri;
import org.polyfrost.polydium.iris.pipeline.transform.Patch;
import org.polyfrost.polydium.iris.shaderpack.texture.TextureStage;

import java.util.Set;

public class DHParameters extends Parameters {
	public DHParameters(Patch patch, Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap,
		Set<String> textureOverrides) {
		super(patch, textureMap, textureOverrides);
	}

	@Override
	public TextureStage getTextureStage() {
		return TextureStage.GBUFFERS_AND_SHADOW;
	}
}
