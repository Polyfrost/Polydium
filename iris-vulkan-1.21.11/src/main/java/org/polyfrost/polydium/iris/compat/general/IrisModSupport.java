package org.polyfrost.polydium.iris.compat.general;

import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.world.level.block.state.BlockState;

public class IrisModSupport {
	public static final IrisModSupport INSTANCE = new IrisModSupport();

	public BlockState getModelPartState(BlockModelPart model) {
		return ((IrisModelPart) model).getBlockAppearance();
	}
}
