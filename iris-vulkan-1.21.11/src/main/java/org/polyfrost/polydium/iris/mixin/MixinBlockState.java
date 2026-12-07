package org.polyfrost.polydium.iris.mixin;

import org.polyfrost.polydium.iris.compat.general.IrisModelPart;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockModelPart.class)
public interface MixinBlockState extends IrisModelPart {
	//public BlockState getBlockAppearance() {
	//	return Blocks.AIR.defaultBlockState();
	//}
}
