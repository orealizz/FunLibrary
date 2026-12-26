package su.funtime.library.text.placeholder.impl

import su.funtime.library.text.format.impl.MiniMessageFormatter
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.text.placeholder.PlaceholderRegistry
import su.funtime.library.text.placeholder.PlaceholderResolver

object CustomPlaceholderResolver : PlaceholderResolver {
    override fun resolve(name: String, context: PlaceholderContext): Any? {
        val key = name.lowercase()
        if (MiniMessageFormatter.reserved(key)) return null
        return context.values[key] ?: context.placeholders[key]?.invoke(context)
            ?: PlaceholderRegistry.resolve(key, context)
    }
}
