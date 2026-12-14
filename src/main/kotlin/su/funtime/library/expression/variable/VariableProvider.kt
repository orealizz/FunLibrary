package su.funtime.library.expression.variable

import su.funtime.library.expression.ExpressionContext

fun interface VariableProvider {
    fun resolve(context: ExpressionContext): Any
}
