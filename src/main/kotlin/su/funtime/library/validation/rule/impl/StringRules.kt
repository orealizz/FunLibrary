package su.funtime.library.validation.rule.impl

import su.funtime.library.validation.Validator

fun Validator<String>.notBlank(message: String = "Строка не должна быть пустой") =
    check(message, "not_blank") { it.isNotBlank() }

fun Validator<String>.length(min: Int, max: Int, message: String = "Допустимая длина от $min до $max") {
    require(min >= 0 && max >= min) { "Некорректные границы длины" }
    check(message, "length") { it.length in min..max }
}

fun Validator<String>.matches(pattern: Regex, message: String = "Неверный формат строки") =
    check(message, "pattern") { pattern.matches(it) }

fun Validator<String>.oneOf(vararg values: String, ignoreCase: Boolean = false) {
    require(values.isNotEmpty()) { "Укажите допустимые значения" }
    check("Допустимые значения: " + values.joinToString(), "one_of") { input ->
        values.any { it.equals(input, ignoreCase) }
    }
}
