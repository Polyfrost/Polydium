package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.expression;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.FunctionContext;
import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function.FunctionReturn;

import java.util.Collection;

public interface Expression {
	void evaluateTo(FunctionContext context, FunctionReturn functionReturn);

	default Expression partialEval(FunctionContext context, FunctionReturn functionReturn) {
		return this;
	}

	void listVariables(Collection<? super VariableExpression> variables);
}
