package su.funtime.library.validation.rule

import su.funtime.library.validation.ValidationContext

fun interface ValidationRule<in T> {
    fun validate(value: T, context: ValidationContext)
}
