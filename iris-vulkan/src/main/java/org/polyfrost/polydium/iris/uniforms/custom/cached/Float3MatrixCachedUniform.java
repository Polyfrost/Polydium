package org.polyfrost.polydium.iris.uniforms.custom.cached;

import org.polyfrost.polydium.iris.gl.IrisRenderSystem;
import org.polyfrost.polydium.iris.gl.uniform.UniformUpdateFrequency;
import org.polyfrost.polydium.iris.parsing.MatrixType;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;

import java.util.function.Supplier;

public class Float3MatrixCachedUniform extends VectorCachedUniform<Matrix3fc> {
	final private float[] buffer = new float[9];

	public Float3MatrixCachedUniform(String name, UniformUpdateFrequency updateFrequency, Supplier<Matrix3fc> supplier) {
		super(name, updateFrequency, new Matrix3f(), supplier);
	}

	@Override
	protected void setFrom(Matrix3fc other) {
		((Matrix3f) this.cached).set(other);
	}

	@Override
	public void push(int location) {
		// `gets` the values from the matrix and put's them into a buffer
		this.cached.get(buffer);
		IrisRenderSystem.uniformMatrix3fv(location, false, buffer);
	}

	@Override
	public MatrixType<Matrix3f> getType() {
		return MatrixType.MAT3;
	}
}
