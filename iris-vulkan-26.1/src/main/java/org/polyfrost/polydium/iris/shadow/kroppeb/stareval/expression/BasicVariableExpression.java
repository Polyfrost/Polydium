package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.expression;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.FunctionContext;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.FunctionReturn;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.Type;

public class BasicVariableExpression implements VariableExpression {
	final private String name;
	final private Type type;

	public BasicVariableExpression(String name, Type type) {
		this.name = name;
		this.type = type;
	}

	@Override
	public void evaluateTo(FunctionContext c, FunctionReturn r) {
		c.getVariable(name).evaluateTo(c, r);
	}

	@Override
	public Expression partialEval(FunctionContext context, FunctionReturn functionReturn) {
		if (context.hasVariable(this.name)) {
			context.getVariable(this.name).evaluateTo(context, functionReturn);
			return type.createConstant(functionReturn);
		} else {
			return this;
		}
	}

}
