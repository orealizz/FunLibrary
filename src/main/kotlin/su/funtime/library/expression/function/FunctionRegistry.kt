package su.funtime.library.expression.function

import com.ezylang.evalex.config.ExpressionConfiguration
import com.ezylang.evalex.config.MapBasedFunctionDictionary
import su.funtime.library.expression.ExpressionEngine
import su.funtime.library.expression.ExpressionValue.Type
import su.funtime.library.expression.function.impl.MathFunctions
import su.funtime.library.expression.function.impl.PlayerFunctions
import su.funtime.library.expression.function.impl.RandomFunctions

class FunctionRegistry internal constructor(private val engine: ExpressionEngine) {
    private val custom = mutableMapOf<String, ExpressionFunction>()
    private val defaults = ExpressionConfiguration.defaultConfiguration().also {
        MathFunctions.register(it)
        RandomFunctions.register(it)
        PlayerFunctions.register(it)
    }

    fun register(name: String, count: Int, body: FunctionBody) {
        require(count >= 0) { "Количество аргументов не может быть отрицательным" }
        register(name, ExpressionFunction(name, count, body = body))
    }

    fun register(name: String, vararg types: Type, body: FunctionBody) {
        register(name, ExpressionFunction(name, types.size, types.toList(), body = body))
    }

    private fun register(name: String, function: ExpressionFunction) = synchronized(engine) {
        require(name.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*"))) { "Недопустимое имя функции «$name»" }
        require(!defaults.functionDictionary.hasFunction(name)) { "Функция «$name» уже встроена в движок" }
        custom[name.uppercase()] = function
        engine.clearCache()
    }

    fun unregister(name: String): Boolean = synchronized(engine) {
        if (custom.remove(name.uppercase()) == null) return false
        engine.clearCache()
        true
    }

    internal fun configuration(): ExpressionConfiguration {
        val dictionary = MapBasedFunctionDictionary()
        val standard = defaults.functionDictionary
        for (name in standard.availableFunctionNames) dictionary.addFunction(name, standard.getFunction(name))
        custom.forEach(dictionary::addFunction)
        return ExpressionConfiguration.builder().functionDictionary(dictionary).build()
    }
}
