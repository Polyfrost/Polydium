package org.polyfrost.polydium.iris.pipeline.transform.parameter;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import org.polyfrost.polydium.iris.gl.texture.TextureType;
import org.polyfrost.polydium.iris.helpers.Tri;
import org.polyfrost.polydium.iris.pipeline.transform.Patch;
import org.polyfrost.polydium.iris.shaderpack.texture.TextureStage;

import java.util.Set;

public class ComputeParameters extends TextureStageParameters {
	// WARNING: adding new fields requires updating hashCode and equals methods!

	public ComputeParameters(Patch patch, TextureStage stage, Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> textureMap,
		Set<String> textureOverrides) {
		super(patch, stage, textureMap, textureOverrides);
	}

	// since this class has no fields, hashCode() and equals() are inherited from
	// TextureStageParameters
}
