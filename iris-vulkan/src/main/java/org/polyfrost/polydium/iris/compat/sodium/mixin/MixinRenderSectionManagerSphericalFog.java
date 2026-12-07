package org.polyfrost.polydium.iris.compat.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.CoordinateSectionVisitor;
import net.caffeinemc.mods.sodium.client.render.chunk.tree.RemovableMultiForest;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import org.polyfrost.polydium.iris.shadows.ShadowRenderingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sodium 0.9.3+ only: older versions have no spherical fog flag on {@code traverse}.
 */
@Mixin(RenderSectionManager.class)
public abstract class MixinRenderSectionManagerSphericalFog {
	@WrapOperation(method = "renderOutOfGraph", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/tree/RemovableMultiForest;traverse(Lnet/caffeinemc/mods/sodium/client/render/chunk/lists/CoordinateSectionVisitor;Lnet/caffeinemc/mods/sodium/client/render/viewport/Viewport;FZ)V"))
	private void iris$traverseFix(RemovableMultiForest instance, CoordinateSectionVisitor coordinateSectionVisitor, Viewport viewport,
		float v, boolean b, Operation<Void> original) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered()) {
			// this is needed to fix an issue with spherical fog in this path
			original.call(instance, coordinateSectionVisitor, viewport, v, false);
		} else {
			original.call(instance, coordinateSectionVisitor, viewport, v, b);
		}
	}
}
