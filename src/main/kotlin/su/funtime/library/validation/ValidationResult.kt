package su.funtime.library.validation

import su.funtime.library.validation.exception.ValidationException

class ValidationResult internal constructor(errors: List<ValidationError>) {
    val errors: List<ValidationError> = java.util.List.copyOf(errors)
    val isValid get() = errors.isEmpty()
    val isInvalid get() = !isValid
    fun errorsFor(path: String) = errors.filter { it.path == path }

    fun throwIfInvalid() {
        if (isInvalid) throw ValidationException(this)
    }
}
