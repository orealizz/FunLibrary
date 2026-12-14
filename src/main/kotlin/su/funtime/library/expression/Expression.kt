package su.funtime.library.expression

import com.ezylang.evalex.Expression as NativeExpression
import com.ezylang.evalex.data.EvaluationValue
import su.funtime.library.expression.exception.ExpressionException
import su.funtime.library.expression.exception.checkedExpression
import java.math.BigDecimal

class Expression internal constructor(
    private val engine: ExpressionEngine,
    internal val template: NativeExpression
) {
    val source: String get() = template.expressionString

    fun evaluate(vararg variables: Pair<String, Any>) = evaluate(mapOf(*variables))

    fun evaluate(variables: Map<String, Any>) = evaluate(ExpressionContext(variables = variables))

    fun evaluate(context: ExpressionContext): ExpressionValue {
        val current = engine.resolve(this)
        return checkedExpression(source) {
            val snapshot = context.snapshot()
            val invocation = current.copy(ContextAccessor(snapshot, engine.variables.snapshot(), current::convertValue))
            invocation.withValues(snapshot.variables)
            ExpressionValue(invocation.evaluate(), source)
        }
    }
}

class ExpressionValue internal constructor(private val value: EvaluationValue, private val origin: String) {
    enum class Type(val title: String) {
        NUMBER("число"), STRING("строка"), BOOLEAN("логическое значение")
    }

    internal fun expect(type: Type) {
        if (value.dataType.name != type.name) {
            throw ExpressionException("Ожидалось ${type.title}, получено ${value.dataType} — $origin")
        }
    }

    fun asDecimal(): BigDecimal {
        expect(Type.NUMBER)
        return value.numberValue
    }

    fun asDouble(): Double = asDecimal().toDouble().also {
        if (!it.isFinite()) throw ExpressionException("Число выходит за пределы Double — $origin")
    }

    fun asInt(): Int = exact { intValueExact() }
    fun asLong(): Long = exact { longValueExact() }

    private inline fun <T> exact(convert: BigDecimal.() -> T): T = try {
        asDecimal().convert()
    } catch (error: ArithmeticException) {
        throw ExpressionException("Ожидалось целое число в допустимом диапазоне — $origin", error)
    }

    fun asBoolean(): Boolean {
        expect(Type.BOOLEAN)
        return value.booleanValue
    }

    fun asString(): String {
        expect(Type.STRING)
        return value.stringValue
    }
}
