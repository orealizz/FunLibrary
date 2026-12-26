package su.funtime.library.expression.function.impl

import com.ezylang.evalex.config.ExpressionConfiguration
import com.ezylang.evalex.data.EvaluationValue
import com.ezylang.evalex.functions.FunctionIfc
import com.ezylang.evalex.parser.Token
import su.funtime.library.expression.ExpressionValue
import su.funtime.library.expression.ExpressionValue.Type.NUMBER
import su.funtime.library.expression.function.ExpressionFunction

internal object MathFunctions {
    fun register(config: ExpressionConfiguration) {
        val dictionary = config.functionDictionary
        val aggregates = setOf("SUM", "MAX", "MIN", "AVERAGE")
        val numeric = setOf("ABS", "CEILING", "FLOOR", "ROUND", "SQRT", "LOG", "LOG10", "FACT")
        for (name in numeric + aggregates) {
            val native = dictionary.getFunction(name)
            dictionary.addFunction(name, object : FunctionIfc by native {
                override fun validatePreEvaluation(token: Token, vararg values: EvaluationValue) {
                    values.forEachIndexed { index, value ->
                        val origin = "аргумент " + (index + 1) + " функции «$name»"
                        if (name in aggregates && value.isArrayValue) {
                            checkNumbers(value, origin)
                        } else if (name == "ROUND" && index == 1) {
                            ExpressionValue(value, origin).asInt()
                        } else {
                            ExpressionValue(value, origin).expect(NUMBER)
                        }
                    }
                    native.validatePreEvaluation(token, *values)
                }
            })
        }
        val numbers = List(3) { NUMBER }
        dictionary.addFunction("clamp", ExpressionFunction("clamp", 3, numbers) { _, args ->
            val (value, min, max) = args.map { it.asDecimal() }
            require(min <= max) { "Нижняя граница больше верхней" }
            value.coerceIn(min, max)
        })
        dictionary.addFunction("lerp", ExpressionFunction("lerp", 3, numbers) { _, args ->
            val (start, end, progress) = args.map { it.asDecimal() }
            start + (end - start) * progress
        })
    }

    private fun checkNumbers(value: EvaluationValue, origin: String) {
        if (value.isArrayValue) value.arrayValue.forEach { checkNumbers(it, origin) }
        else ExpressionValue(value, origin).expect(NUMBER)
    }
}
