package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.tree;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.ExpressionElement;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.parser.BinaryOp;

public record BinaryExpressionElement(BinaryOp op, ExpressionElement left, ExpressionElement right) implements ExpressionElement {


	@Override
	public String toString() {
		return "BinaryExpr{ {" + this.left + "} " + this.op + " {" + this.right + "} }";
	}
}
