package su.funtime.library.text.placeholder

fun interface PlaceholderResolver {
    fun resolve(name: String, context: PlaceholderContext): Any?
}
