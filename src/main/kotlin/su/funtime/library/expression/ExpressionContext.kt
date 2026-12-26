package su.funtime.library.expression

import com.ezylang.evalex.data.MapBasedDataAccessor
import com.ezylang.evalex.data.EvaluationValue
import org.bukkit.entity.Player
import su.funtime.library.expression.exception.ExpressionException
import su.funtime.library.expression.variable.VariableProvider

data class ExpressionContext(
    val player: Player? = null,
    val variables: Map<String, Any> = emptyMap(),
    val data: Map<String, Any> = emptyMap()
) {
    internal fun snapshot() = copy(variables = variables.toMap(), data = data.toMap())
}

internal class ContextAccessor(
    val context: ExpressionContext,
    private val providers: Map<String, VariableProvider>,
    private val convert: (Any) -> EvaluationValue
) : MapBasedDataAccessor() {
    override fun getData(variable: String): EvaluationValue? {
        super.getData(variable)?.let { return it }
        val provider = providers[variable.lowercase()] ?: return null
        return try {
            convert(provider.resolve(context)).also { setData(variable, it) }
        } catch (error: Exception) {
            throw ExpressionException("Ошибка переменной «$variable» — " + error.message, error)
        }
    }
}
