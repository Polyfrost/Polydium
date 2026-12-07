package org.polyfrost.polydium.iris.pipeline;

import com.mojang.blaze3d.textures.GpuTextureView;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import org.polyfrost.polydium.iris.compat.dh.DHCompat;
import org.polyfrost.polydium.iris.features.FeatureFlags;
import org.polyfrost.polydium.iris.gl.texture.TextureType;
import org.polyfrost.polydium.iris.helpers.Tri;
import org.polyfrost.polydium.iris.mixin.LevelRendererAccessor;
import org.polyfrost.polydium.iris.shaderpack.properties.CloudSetting;
import org.polyfrost.polydium.iris.shaderpack.properties.ParticleRenderingSettings;
import org.polyfrost.polydium.iris.shaderpack.texture.TextureStage;
import org.polyfrost.polydium.iris.uniforms.FrameUpdateNotifier;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;

import java.util.OptionalInt;
import java.util.Set;

public interface WorldRenderingPipeline {
	void beginLevelRendering();

	void renderShadows(LevelRendererAccessor worldRenderer, Camera playerCamera, CameraRenderState renderState);

	void addDebugText(DebugScreenDisplayer messages);

	OptionalInt getForcedShadowRenderDistanceChunksForDisplay();

	Object2ObjectMap<Tri<String, TextureType, TextureStage>, String> getTextureMap();

	default Set<String> getTextureOverrides(TextureStage stage) {
		return Set.of();
	}

	WorldRenderingPhase getPhase();

	void setPhase(WorldRenderingPhase phase);

	void setOverridePhase(WorldRenderingPhase phase);

	int getCurrentNormalTexture();

	int getCurrentSpecularTexture();

	void onSetAlbedoTex(GpuTextureView id);

	void beginHand();

	void beginTranslucents();

	void finalizeLevelRendering();

	void finalizeGameRendering();

	void destroy();

	FrameUpdateNotifier getFrameUpdateNotifier();

	boolean shouldDisableVanillaEntityShadows();

	boolean shouldDisableDirectionalShading();

	boolean shouldDisableFrustumCulling();

	boolean shouldDisableOcclusionCulling();

	CloudSetting getCloudSetting();

	boolean shouldRenderUnderwaterOverlay();

	boolean shouldRenderVignette();

	boolean shouldRenderSun();

	boolean shouldRenderWeather();

	boolean shouldRenderWeatherParticles();

	boolean shouldRenderMoon();

	boolean shouldRenderStars();

	boolean shouldRenderSkyDisc();

	boolean shouldWriteRainAndSnowToDepthBuffer();

	ParticleRenderingSettings getParticleRenderingSettings();

	boolean allowConcurrentCompute();

	boolean hasFeature(FeatureFlags flags);

	float getSunPathRotation();

	DHCompat getDHCompat();

	void setIsMainBound(boolean mainBound);

	void onBeginClear();

	boolean supportsEndFlash();

	int getAlbedoTex();
}
