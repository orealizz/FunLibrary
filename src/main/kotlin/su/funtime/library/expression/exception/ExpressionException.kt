package su.funtime.library.expression.exception

import com.ezylang.evalex.BaseException
import com.ezylang.evalex.parser.ParseException

class ExpressionException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

internal inline fun <T> checkedExpression(source: String, action: () -> T): T {
    try {
        return action()
    } catch (error: Exception) {
        val token = (error as? BaseException)?.tokenString
        val message = error.message.orEmpty()
        val reason = when {
            error is ExpressionException -> message
            message.startsWith("Undefined function") -> "Неизвестная функция «$token»"
            message.startsWith("Variable or constant") -> "Неизвестная переменная «$token»"
            message.contains("parameters for function") -> "Неверное количество аргументов функции «$token»"
            error is ParseException -> "Синтаксическая ошибка у «$token»"
            message.contains("by zero", true) || message.contains("division undefined", true) -> "Деление на ноль"
            message.contains("non-negative", true) || message.contains("negative", true) -> "Аргумент «$token» должен быть неотрицательным"
            message.contains("must not be zero", true) -> "Аргумент «$token» не должен быть нулём"
            message.contains("recursion depth", true) -> "Превышена глубина вложенности выражения"
            error is ArithmeticException -> "Арифметическая ошибка"
            error is BaseException -> "Недопустимые аргументы или типы для «$token»"
            else -> "Ошибка вычисления или преобразования значения"
        }
        val position = if (error is BaseException) " (позиция ${error.startPosition})" else ""
        throw ExpressionException("$reason$position в выражении «$source»", error)
    }
}
