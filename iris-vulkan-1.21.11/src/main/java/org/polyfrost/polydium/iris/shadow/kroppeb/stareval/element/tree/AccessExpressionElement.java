package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.tree;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.AccessibleExpressionElement;

public record AccessExpressionElement(AccessibleExpressionElement base, String index) implements AccessibleExpressionElement {


	@Override
	public String toString() {
		return "Access{" + this.base + "[" + this.index + "]}";
	}
}
