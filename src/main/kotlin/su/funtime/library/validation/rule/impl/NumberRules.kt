package su.funtime.library.validation.rule.impl

import su.funtime.library.validation.Validator

private fun Number.finiteNumber() = when (this) {
    is Double -> isFinite()
    is Float -> isFinite()
    else -> true
}

fun <T> Validator<T>.min(bound: T, message: String = "Минимум $bound") where T : Number, T : Comparable<T> {
    require(bound.finiteNumber()) { "Граница должна быть конечной" }
    check(message, "min") { it.finiteNumber() && it >= bound }
}

fun <T> Validator<T>.max(bound: T, message: String = "Максимум $bound") where T : Number, T : Comparable<T> {
    require(bound.finiteNumber()) { "Граница должна быть конечной" }
    check(message, "max") { it.finiteNumber() && it <= bound }
}

fun <T> Validator<T>.between(low: T, high: T, message: String = "Число должно быть от $low до $high")
    where T : Number, T : Comparable<T> {
    require(low.finiteNumber() && high.finiteNumber() && low <= high) { "Некорректные границы диапазона" }
    check(message, "range") { it.finiteNumber() && it >= low && it <= high }
}

fun <T : Number> Validator<T>.positive(message: String = "Число должно быть положительным") =
    check(message, "positive") { it.finiteNumber() && it.toString().toBigDecimal().signum() > 0 }

fun <T : Number> Validator<T>.finite(message: String = "Число должно быть конечным") =
    check(message, "finite") { it.finiteNumber() }
