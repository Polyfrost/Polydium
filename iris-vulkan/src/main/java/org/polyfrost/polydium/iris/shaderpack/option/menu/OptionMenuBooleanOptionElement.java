package org.polyfrost.polydium.iris.shaderpack.option.menu;

import org.polyfrost.polydium.iris.shaderpack.option.BooleanOption;
import org.polyfrost.polydium.iris.shaderpack.option.values.OptionValues;
import org.polyfrost.polydium.iris.shaderpack.properties.ShaderProperties;

public class OptionMenuBooleanOptionElement extends OptionMenuOptionElement {
	public final BooleanOption option;

	public OptionMenuBooleanOptionElement(String elementString, OptionMenuContainer container, ShaderProperties shaderProperties,
		OptionValues values, BooleanOption option) {
		super(elementString, container, shaderProperties, values);
		this.option = option;
	}
}
