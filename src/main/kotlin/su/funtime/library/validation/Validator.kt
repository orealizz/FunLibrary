package su.funtime.library.validation

import su.funtime.library.validation.rule.ValidationRule
import kotlin.reflect.KProperty1

@DslMarker
annotation class ValidationDsl

@ValidationDsl
class Validator<T> private constructor() : ValidationRule<T> {
    private val rules = mutableListOf<ValidationRule<T>>()
    private var built = false

    companion object {
        operator fun <T> invoke(block: Validator<T>.() -> Unit): Validator<T> =
            Validator<T>().apply(block).also { it.built = true }
    }

    fun rule(rule: ValidationRule<T>) {
        kotlin.check(!built) { "Валидатор уже создан" }
        rules += rule
    }

    fun check(message: String, code: String = "invalid", predicate: (T) -> Boolean) {
        rule { value, context ->
            if (!predicate(value)) context.error(message, code)
        }
    }

    fun <V> field(name: String, getter: (T) -> V, block: Validator<V>.() -> Unit) {
        val nested = Validator<V>(block)
        rule { value, context -> nested.validate(getter(value), context.child(name)) }
    }

    fun <V> field(property: KProperty1<T, V>, block: Validator<V>.() -> Unit) =
        field(property.name, property::get, block)

    override fun validate(value: T, context: ValidationContext) {
        for (rule in rules) rule.validate(value, context)
    }

    fun validate(value: T, path: String = ""): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        validate(value, ValidationContext(path, errors))
        return ValidationResult(errors)
    }

    fun validateOrThrow(value: T, path: String = ""): T {
        validate(value, path).throwIfInvalid()
        return value
    }
}

fun <T : Any> Validator<T?>.required(
    message: String = "Обязательное значение отсутствует",
    block: Validator<T>.() -> Unit = {}
) {
    val nested = Validator<T>(block)
    rule { value, context ->
        if (value == null) context.error(message, "required") else nested.validate(value, context)
    }
}

fun <T : Any> Validator<T?>.optional(block: Validator<T>.() -> Unit) {
    val nested = Validator<T>(block)
    rule { value, context -> if (value != null) nested.validate(value, context) }
}
