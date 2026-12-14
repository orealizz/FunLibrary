package su.funtime.library.validation.exception

import su.funtime.library.validation.ValidationResult

class ValidationException(val result: ValidationResult) :
    IllegalArgumentException(result.errors.joinToString("\n", "Ошибки проверки:\n"))
