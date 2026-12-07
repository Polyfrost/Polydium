package org.polyfrost.polydium.iris.mixin.entity_render_context;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.polydium.iris.layer.BlockEntityRenderStateShard;
import org.polyfrost.polydium.iris.layer.OuterWrappedRenderType;
import org.polyfrost.polydium.iris.vertices.ImmediateState;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GlyphRenderTypes.class)
public class MixinGlyphRenderType {
	@WrapMethod(method = "select")
	private RenderType iris$select(Font.DisplayMode displayMode, Operation<RenderType> original) {
		RenderType renderType = original.call(displayMode);
		if (ImmediateState.isRenderingBEs) {
			renderType = OuterWrappedRenderType.wrapExactlyOnce("polydium_iris:block_entity", renderType, BlockEntityRenderStateShard.INSTANCE);
		}
		return renderType;
	}
}
