package su.funtime.library.expression.function.impl

import com.ezylang.evalex.config.ExpressionConfiguration
import su.funtime.library.expression.ExpressionValue.Type.NUMBER
import su.funtime.library.expression.function.ExpressionFunction
import java.util.concurrent.ThreadLocalRandom

internal object RandomFunctions {
    fun register(config: ExpressionConfiguration) {
        val dictionary = config.functionDictionary
        val standard = dictionary.getFunction("RANDOM")
        val numbers = listOf(NUMBER, NUMBER)
        dictionary.addFunction("random", ExpressionFunction("random", 2, numbers, standard) { _, args ->
            val min = args[0].asDouble()
            val max = args[1].asDouble()
            require(min <= max && (max - min).isFinite()) { "Некорректный диапазон случайных чисел" }
            if (min == max) min else ThreadLocalRandom.current().nextDouble(min, max)
        })
        dictionary.addFunction("random_int", ExpressionFunction("random_int", 2, numbers) { _, args ->
            val min = args[0].asInt()
            val max = args[1].asInt()
            require(min <= max) { "Нижняя граница больше верхней" }
            ThreadLocalRandom.current().nextLong(min.toLong(), max.toLong() + 1)
        })
        dictionary.addFunction("chance", ExpressionFunction("chance", 1, listOf(NUMBER)) { _, args ->
            val percent = args.single().asDouble()
            require(percent in 0.0..100.0) { "Вероятность должна быть от 0 до 100 процентов" }
            ThreadLocalRandom.current().nextDouble(100.0) < percent
        })
    }
}
