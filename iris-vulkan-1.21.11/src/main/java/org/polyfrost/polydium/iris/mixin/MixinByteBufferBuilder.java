package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import org.polyfrost.polydium.iris.vertices.MojangBufferAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ByteBufferBuilder.class)
public class MixinByteBufferBuilder implements MojangBufferAccessor {
	@Shadow
	long pointer;

	@Override
	public long getPointer() {
		return this.pointer;
	}
}
