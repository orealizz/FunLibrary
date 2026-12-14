package su.funtime.library.validation

data class ValidationError(
    val path: String,
    val message: String,
    val code: String = "invalid"
) {
    override fun toString() = if (path.isBlank()) message else "$path: $message"
}
