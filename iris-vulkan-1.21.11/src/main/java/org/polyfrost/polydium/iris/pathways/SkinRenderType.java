package org.polyfrost.polydium.iris.pathways;

import com.mojang.blaze3d.platform.NativeImage;
import org.polyfrost.polydium.iris.mixinterface.AbstractTextureExtended;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class SkinRenderType {
	public static RenderType get(Identifier skin) {
		var texture = Minecraft.getInstance().getTextureManager().getTexture(skin);
		var extended = (AbstractTextureExtended) texture;
		var transparency = extended.iris$getTransparency();

		if (transparency == null && texture instanceof DynamicTexture dynamic && dynamic.getPixels() != null) {
			transparency = Transparency.of(dynamic.getPixels());
			extended.iris$setTransparency(transparency);
		}

		if (transparency == null || transparency.hasTranslucent()) {
			return RenderTypes.entityTranslucent(skin);
		}

		return transparency.hasTransparent() ? RenderTypes.entityCutout(skin) : RenderTypes.entitySolid(skin);
	}

	/**
	 * 1.21.11 has no {@code com.mojang.blaze3d.platform.Transparency}; this mirrors it and {@code NativeImage.computeTransparency()}.
	 */
	public record Transparency(boolean hasTransparent, boolean hasTranslucent) {
		public static Transparency of(NativeImage image) {
			if (image.format() != NativeImage.Format.RGBA) {
				return new Transparency(false, false);
			}

			boolean transparent = false;
			boolean translucent = false;
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					int alpha = ARGB.alpha(image.getPixel(x, y));
					if (alpha == 0) {
						transparent = true;
					} else if (alpha != 255) {
						translucent = true;
					}
				}
			}
			return new Transparency(transparent, translucent);
		}
	}
}
