package org.polyfrost.polydium.iris.uniforms.custom.cached;

import com.mojang.blaze3d.opengl.GlStateManager;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.FunctionReturn;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.Type;
import org.polyfrost.polydium.iris.gl.uniform.UniformUpdateFrequency;

import java.util.function.BooleanSupplier;

public class BooleanCachedUniform extends CachedUniform {

	final private BooleanSupplier supplier;
	private boolean cached;

	public BooleanCachedUniform(String name, UniformUpdateFrequency updateFrequency, BooleanSupplier supplier) {
		super(name, updateFrequency);
		this.supplier = supplier;
	}

	@Override
	protected boolean doUpdate() {
		boolean prev = this.cached;
		this.cached = this.supplier.getAsBoolean();
		return prev != cached;
	}

	@Override
	public void push(int location) {
		GlStateManager._glUniform1i(location, this.cached ? 1 : 0);
	}

	@Override
	public void writeTo(FunctionReturn functionReturn) {
		functionReturn.booleanReturn = this.cached;
	}

	@Override
	public Type getType() {
		return Type.Boolean;
	}
}
