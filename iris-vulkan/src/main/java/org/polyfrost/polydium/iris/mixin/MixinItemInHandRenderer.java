package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.mixinterface.ItemInHandInterface;
import org.polyfrost.polydium.iris.pathways.HandRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer implements ItemInHandInterface {

	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void iris$skipTranslucentHands(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand, float attack,
		ItemStack itemStack, float inverseArmHeight, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, CallbackInfo ci) {
		if (Iris.isPackInUseQuick()) {
			if (HandRenderer.getInstance().isRenderingSolid() == HandRenderer.getInstance().isHandTranslucent(itemStack)) {
				ci.cancel();
			}
		}
	}

	@Unique
	private HandRenderer customRenderer;

	@Override
	public void iris$renderHandsWithCustomRenderer(HandRenderer handRenderer, float tickDelta, PoseStack poseStack, SubmitNodeStorage submitNodeCollector, @Nullable LocalPlayer player, int packedLightCoords) {
		customRenderer = handRenderer;
		this.submitHandsWithItems(tickDelta, poseStack, submitNodeCollector, player, packedLightCoords);
		customRenderer = null;
	}


	@Inject(method = "submitHandsWithItems", at = @At(value = "RETURN"))
	private void iris$wrapHand2(float frameInterp, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int lightCoords, CallbackInfo ci) {
		if (customRenderer != null) {
			customRenderer.endRender();
		}
	}

	@Shadow
	private ItemStack mainHandItem;
	@Shadow
	private ItemStack offHandItem;

	@Shadow
	public abstract void submitHandsWithItems(float frameInterp, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int lightCoords);

	@Override
	public boolean iris$isAnyHandTranslucent () {
		return HandRenderer.getInstance().isHandTranslucent(mainHandItem) || HandRenderer.getInstance().isHandTranslucent(offHandItem);
	}

	@Override
	public boolean iris$isAnyHandSolid () {
		return !(HandRenderer.getInstance().isHandTranslucent(mainHandItem) && HandRenderer.getInstance().isHandTranslucent(offHandItem));
	}
}
