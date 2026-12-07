package org.polyfrost.polydium.iris.pathways.colorspace;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.gl.framebuffer.ViewportData;
import org.polyfrost.polydium.iris.gl.sampler.GlSampler;
import org.polyfrost.polydium.iris.gl.sampler.SamplerHolder.TextureBinding;
import org.polyfrost.polydium.iris.gl.uniform.UniformUpdateFrequency;
import org.polyfrost.polydium.iris.helpers.StringPair;
import org.polyfrost.polydium.iris.pipeline.programs.CompositeProgram;
import org.polyfrost.polydium.iris.pipeline.transform.PatchShaderType;
import org.polyfrost.polydium.iris.samplers.PackSamplers;
import org.polyfrost.polydium.iris.samplers.SamplerHeapLayout;
import org.polyfrost.polydium.iris.shaderpack.preprocessor.JcppProcessor;
import org.polyfrost.polydium.iris.targets.ColorAttachmentPlan;
import org.joml.Matrix4f;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class ColorSpaceFragmentConverter implements ColorSpaceConverter {
	private ColorSpace colorSpace;
	private CompositeProgram program;
	private final PackSamplers samplers;
	private GpuTexture swap;
	private GpuTextureView swapView, target;

	public ColorSpaceFragmentConverter(PackSamplers samplers, int width, int height, ColorSpace colorSpace) {
		this.samplers = samplers;
		// Reserve this draw binding even when starting in sRGB, so switching color spaces does not change the pack layout.
		samplers.register(SamplerHeapLayout.Type.SAMPLER2D, "colorSpace/input", true);
		rebuildProgram(width, height, colorSpace);
	}

	@Override
	public void rebuildProgram(int width, int height, ColorSpace colorSpace) {
		this.close();
		this.colorSpace = colorSpace;

		if (colorSpace == ColorSpace.SRGB) {
			return;
		}

		String vertex;
		String fragment;

		try (var vs = Objects.requireNonNull(this.getClass().getResourceAsStream("/polydium_iris/colorSpace.vsh")); var fs = Objects.requireNonNull(
			this.getClass().getResourceAsStream("/polydium_iris/colorSpace.csh"))) {
			vertex = new String(vs.readAllBytes(), StandardCharsets.UTF_8).replace("iris_Position", "Position").replace("iris_UV0", "UV0");
			fragment = new String(fs.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}

		var defines = new ArrayList<StringPair>();
		defines.add(new StringPair("CURRENT_COLOR_SPACE", Integer.toString(colorSpace.ordinal())));

		for (var space : ColorSpace.values()) {
			defines.add(new StringPair(space.name(), Integer.toString(space.ordinal())));
		}

		fragment = JcppProcessor.glslPreprocessSource(fragment, defines);

		var outputs = new ColorAttachmentPlan.Builder().program("colorSpace", new int[]{0}, Set.of()).build(1).program("colorSpace");
		this.program = new CompositeProgram(this.samplers, "colorSpace",
			Map.of(PatchShaderType.VERTEX, vertex, PatchShaderType.FRAGMENT, fragment), outputs, Collections.singletonList(null));
		this.program.getUniforms()
			.uniformMatrix(UniformUpdateFrequency.ONCE, "projection", () -> new Matrix4f(2, 0, 0, 0, 0, 2, 0, 0, 0, 0, 0, 0, -1, -1, 0, 1));
		this.program.getSamplers()
			.addDrawTextureSampler(new TextureBinding("colorSpace/input", () -> this.target, () -> GlSampler.NEAREST), false, "readImage");
		this.program.getSamplers().finish();
	}

	@Override
	public void prepare(GpuTextureView target) {
		if (this.program == null) return;
		var device = RenderSystem.getDevice();
		int width = target.getWidth(0), height = target.getHeight(0);
		if (this.swap == null || this.swap.getWidth(0) != width || this.swap.getHeight(0) != height
			|| this.swap.getFormat() != target.texture().getFormat()) {
			if (this.swap != null) {
				this.swapView.close();
				this.swap.close();
			}
			this.swap = device.createTexture("Iris color conversion", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC,
				target.texture().getFormat(), width, height, 1, 1);
			this.swapView = device.createTextureView(this.swap);
		}
		this.program.prepare(List.of(this.swapView));
	}

	@Override
	public void process(GpuTextureView target) {
		if (this.colorSpace == ColorSpace.SRGB) return;
		if (this.swap == null || this.swap.getWidth(0) != target.getWidth(0) || this.swap.getHeight(0) != target.getHeight(0)
			|| this.swap.getFormat() != target.texture().getFormat()) this.prepare(target);
		this.target = target;
		try {
			this.program.draw(List.of(this.swapView), new ViewportData(1, 0, 0), 0, 0);
			RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(this.swap, target.texture(), 0, 0, 0, 0, 0,
				target.getWidth(0), target.getHeight(0));
		} finally {
			this.target = null;
		}
	}

	@Override
	public void close() {
		if (this.program != null) {
			this.program.destroy();
			this.program = null;
		}

		if (this.swap != null) {
			this.swapView.close();
			this.swap.close();
			this.swapView = null;
			this.swap = null;
		}
	}
}
