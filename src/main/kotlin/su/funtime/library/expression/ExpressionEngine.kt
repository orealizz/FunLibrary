package su.funtime.library.expression

import com.ezylang.evalex.Expression as NativeExpression
import com.ezylang.evalex.config.ExpressionConfiguration
import su.funtime.library.expression.exception.ExpressionException
import su.funtime.library.expression.exception.checkedExpression
import su.funtime.library.expression.function.ExpressionFunction
import su.funtime.library.expression.function.FunctionRegistry
import su.funtime.library.expression.variable.VariableRegistry

class ExpressionEngine(private val cacheSize: Int = 256) {
    init {
        require(cacheSize > 0) { "Размер кеша должен быть положительным" }
    }

    private val cache = LinkedHashMap<String, Expression>(16, 0.75f, true)
    @Volatile private var configuration: ExpressionConfiguration? = null
    val variables = VariableRegistry()
    val functions = FunctionRegistry(this)

    @Synchronized
    fun compile(source: String): Expression {
        cache[source]?.let { return it }
        if (source.isBlank()) throw ExpressionException("Выражение не может быть пустым")
        val settings = configuration ?: functions.configuration().also { configuration = it }
        val result = checkedExpression(source) {
            val native = NativeExpression(source, settings)
            native.validate()
            for (node in native.allASTNodes) {
                val function = node.token.functionDefinition as? ExpressionFunction ?: continue
                function.checkCount(node.parameters.size)
            }
            Expression(this, native)
        }
        cache[source] = result
        if (cache.size > cacheSize) cache.remove(cache.keys.first())
        return result
    }

    internal fun resolve(expression: Expression): NativeExpression =
        if (expression.template.configuration === configuration) expression.template
        else compile(expression.source).template

    @Synchronized
    fun clearCache() {
        cache.clear()
        configuration = null
    }

    fun validate(source: String): Result<Unit> = try {
        compile(source)
        Result.success(Unit)
    } catch (error: ExpressionException) {
        Result.failure(error)
    }

    fun evaluate(source: String, vararg variables: Pair<String, Any>) = compile(source).evaluate(*variables)
    fun evaluate(source: String, variables: Map<String, Any>) = compile(source).evaluate(variables)
    fun evaluate(source: String, context: ExpressionContext) = compile(source).evaluate(context)
}
