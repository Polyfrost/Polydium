package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.tree;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.ExpressionElement;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.parser.UnaryOp;

public record UnaryExpressionElement(UnaryOp op, ExpressionElement inner) implements ExpressionElement {


	@Override
	public String toString() {
		return "UnaryExpr{" + this.op + " {" + this.inner + "} }";
	}
}
