package su.funtime.library.validation

class ValidationContext internal constructor(
    val path: String,
    private val errors: MutableList<ValidationError>
) {
    fun error(message: String, code: String = "invalid") {
        errors += ValidationError(path, message, code)
    }

    fun child(name: String): ValidationContext {
        require(name.isNotBlank()) { "Имя поля не может быть пустым" }
        return ValidationContext(if (path.isEmpty()) name else "$path.$name", errors)
    }

    internal fun index(index: Int) = ValidationContext("$path[$index]", errors)
}
