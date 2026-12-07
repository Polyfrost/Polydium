package org.polyfrost.polydium.iris.shadow.kroppeb.stareval.function;

import org.polyfrost.polydium.iris.shadow.kroppeb.stareval.expression.Expression;

public interface FunctionContext {
	Expression getVariable(String name);

	boolean hasVariable(String name);
}
