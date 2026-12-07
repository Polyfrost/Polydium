package org.polyfrost.polydium.iris.vertices.sodium;

import org.polyfrost.polydium.iris.vertices.MemoryAccess;
import org.polyfrost.polydium.iris.vertices.views.QuadView;

public class QuadViewEntity implements QuadView {
	private long writePointer;
	private int stride;

	public void setup(long writePointer, int stride) {
		this.writePointer = writePointer;
		this.stride = stride;
	}

	@Override
	public float x(int index) {
		return MemoryAccess.getFloat(writePointer - stride * (3L - index));
	}

	@Override
	public float y(int index) {
		return MemoryAccess.getFloat(writePointer + 4 - stride * (3L - index));
	}

	@Override
	public float z(int index) {
		return MemoryAccess.getFloat(writePointer + 8 - stride * (3L - index));
	}

	@Override
	public float u(int index) {
		return MemoryAccess.getFloat(writePointer + 16 - stride * (3L - index));
	}

	@Override
	public float v(int index) {
		return MemoryAccess.getFloat(writePointer + 20 - stride * (3L - index));
	}
}
