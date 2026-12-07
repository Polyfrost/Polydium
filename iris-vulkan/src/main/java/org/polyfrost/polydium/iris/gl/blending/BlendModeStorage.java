package org.polyfrost.polydium.iris.gl.blending;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BlendModeStorage {
	private static final Int2ObjectMap<BlendMode> buffers = new Int2ObjectOpenHashMap<>();
	private static boolean overridden;
	private static BlendMode blend;

	public static void overrideBlend(BlendMode override) {
		overridden = true;
		blend = override;
		buffers.clear();
	}

	public static void overrideBufferBlend(int index, BlendMode override) {
		if (index < 0) {
			throw new IllegalArgumentException("negative blend attachment");
		}
		buffers.put(index, override);
	}

	public static void restoreBlend() {
		overridden = false;
		blend = null;
		buffers.clear();
	}

	public static List<BlendMode> snapshot(int attachments, BlendMode defaultBlend) {
		List<BlendMode> states = new ArrayList<>(attachments);
		for (int i = 0; i < attachments; i++) {
			states.add(buffers.containsKey(i) ? buffers.get(i) : overridden ? blend : defaultBlend);
		}
		return Collections.unmodifiableList(states);
	}
}
