package org.polyfrost.polydium.iris.pipeline;

import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BindGroupLayout.UniformDescription;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.polyfrost.polydium.iris.pipeline.programs.ExtendedShader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A vanilla pipeline as drawn by an Iris world shader: the source pipeline, the vertex formats its buffers use, and the
 * uniforms and samplers it declares.
 */
public record IrisRenderPipeline(ExtendedShader shader, RenderPipeline source, List<VertexFormat> vertexFormats,
	Map<String, UniformDescription> uniforms, Set<String> samplers) {
	public IrisRenderPipeline(ExtendedShader shader, RenderPipeline source, List<VertexFormat> vertexFormats) {
		this(shader, source, vertexFormats, uniforms(source), Set.copyOf(BindGroupLayout.flattenSamplers(source.getBindGroupLayouts())));
	}

	public IrisRenderPipeline {
		vertexFormats = Collections.unmodifiableList(new ArrayList<>(vertexFormats));
		uniforms = Map.copyOf(uniforms);
		samplers = Set.copyOf(samplers);
	}

	private static Map<String, UniformDescription> uniforms(RenderPipeline source) {
		var uniforms = new LinkedHashMap<String, UniformDescription>();

		for (var uniform : BindGroupLayout.flattenUniforms(source.getBindGroupLayouts())) {
			uniforms.put(uniform.name(), uniform);
		}

		return uniforms;
	}

	public boolean isClosed() {
		return this.shader.isClosed();
	}
}
