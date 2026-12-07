package org.polyfrost.polydium.iris.shaderpack.option.menu;

import org.polyfrost.polydium.iris.shaderpack.option.StringOption;
import org.polyfrost.polydium.iris.shaderpack.option.values.OptionValues;
import org.polyfrost.polydium.iris.shaderpack.properties.ShaderProperties;

public class OptionMenuStringOptionElement extends OptionMenuOptionElement {
	public final StringOption option;

	public OptionMenuStringOptionElement(String elementString, OptionMenuContainer container, ShaderProperties shaderProperties,
		OptionValues values, StringOption option) {
		super(elementString, container, shaderProperties, values);
		this.option = option;
	}
}
