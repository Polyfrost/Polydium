package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.token;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.ExpressionElement;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.PriorityOperatorElement;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.element.tree.UnaryExpressionElement;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.parser.UnaryOp;

public class UnaryOperatorToken extends Token implements PriorityOperatorElement {
	private final UnaryOp op;

	public UnaryOperatorToken(UnaryOp op) {
		this.op = op;
	}

	@Override
	public String toString() {
		return "UnaryOp{" + this.op + "}";
	}

	@Override
	public int getPriority() {
		return -1;
	}

	@Override
	public UnaryExpressionElement resolveWith(ExpressionElement right) {
		return new UnaryExpressionElement(this.op, right);
	}
}
