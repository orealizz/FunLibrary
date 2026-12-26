package su.funtime.library.expression.function

import com.ezylang.evalex.Expression
import com.ezylang.evalex.data.EvaluationValue
import com.ezylang.evalex.functions.FunctionIfc
import com.ezylang.evalex.functions.FunctionParameterDefinition
import com.ezylang.evalex.parser.Token
import su.funtime.library.expression.ContextAccessor
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.expression.ExpressionValue
import su.funtime.library.expression.exception.ExpressionException

typealias FunctionBody = (ExpressionContext, List<ExpressionValue>) -> Any

internal class ExpressionFunction(
    private val name: String,
    private val count: Int,
    private val types: List<ExpressionValue.Type> = emptyList(),
    private val zeroArgumentVariant: FunctionIfc? = null,
    private val body: FunctionBody
) : FunctionIfc {
    private val parameters = List(if (hasVarArgs()) 1 else count) {
        FunctionParameterDefinition.builder().name("arg$it").isVarArg(hasVarArgs()).build()
    }

    override fun getFunctionParameterDefinitions() = parameters
    override fun hasVarArgs() = zeroArgumentVariant != null

    fun checkCount(size: Int) {
        if (size == count || size == 0 && hasVarArgs()) return
        val expected = if (hasVarArgs()) "0 или $count" else count.toString()
        throw ExpressionException("Функция «$name» ожидает $expected аргументов, получено $size")
    }

    override fun validatePreEvaluation(token: Token, vararg values: EvaluationValue) {
        checkCount(values.size)
    }

    override fun evaluate(expression: Expression, token: Token, vararg values: EvaluationValue): EvaluationValue {
        if (values.isEmpty() && zeroArgumentVariant != null) return zeroArgumentVariant.evaluate(expression, token)
        val context = (expression.dataAccessor as ContextAccessor).context
        val args = values.mapIndexed { index, value ->
            ExpressionValue(value, "аргумент ${index + 1} функции «$name»").also { arg ->
                types.getOrNull(index)?.let(arg::expect)
            }
        }
        try {
            return expression.convertValue(body(context, args))
        } catch (error: Exception) {
            throw ExpressionException("Ошибка функции «$name» — ${error.message ?: error.javaClass.simpleName}", error)
        }
    }
}
