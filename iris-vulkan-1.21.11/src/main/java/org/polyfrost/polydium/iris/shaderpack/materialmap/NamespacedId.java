package org.polyfrost.polydium.iris.shaderpack.materialmap;

public record NamespacedId(String namespace, String name) {
	public NamespacedId(String combined) {
		this(combined.indexOf(':') == -1 ? "minecraft" : combined.substring(0, combined.indexOf(':')), combined.substring(combined.indexOf(':') + 1));
	}

	public String getNamespace() {
		return namespace;
	}

	public String getName() {
		return name;
	}

	@Override
	public String toString() {
		return namespace + ":" + name;
	}
}
