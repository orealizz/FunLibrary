package su.funtime.library.expression.variable

import com.ezylang.evalex.config.ExpressionConfiguration
import org.bukkit.Bukkit
import org.bukkit.entity.Player

class VariableRegistry {
    @Volatile private var providers = emptyMap<String, VariableProvider>()

    @Synchronized
    fun register(name: String, provider: VariableProvider) {
        require(name.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*"))) { "Недопустимое имя переменной «$name»" }
        require(!ExpressionConfiguration.StandardConstants.containsKey(name)) { "Имя «$name» занято константой EvalEx" }
        providers = providers + (name.lowercase() to provider)
    }

    fun constant(name: String, value: Any) = register(name) { value }

    fun registerPlayer(name: String, provider: Player.() -> Any) = register(name) { context ->
        val player = requireNotNull(context.player) { "В контексте отсутствует игрок" }
        check(Bukkit.isPrimaryThread()) { "Переменные игрока доступны только в основном потоке сервера" }
        player.provider()
    }

    operator fun contains(name: String) = name.lowercase() in providers

    @Synchronized
    fun unregister(name: String): Boolean {
        if (name !in this) return false
        providers = providers - name.lowercase()
        return true
    }

    @Synchronized
    fun clear() {
        providers = emptyMap()
    }

    internal fun snapshot() = providers
}
