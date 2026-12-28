package su.funtime.library.text.placeholder

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import net.kyori.adventure.text.PatternReplacementResult
import net.kyori.adventure.text.minimessage.Context
import net.kyori.adventure.text.minimessage.tag.Tag
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.OfflinePlayer
import su.funtime.library.text.format.impl.MiniMessageFormatter
import su.funtime.library.text.format.impl.PlainTextFormatter
import su.funtime.library.text.placeholder.impl.CustomPlaceholderResolver
import su.funtime.library.text.placeholder.impl.PlaceholderAPIResolver

object PlaceholderParser {
    private val papi = Regex("""%[^%\s<>]+%""")
    private val tokens = Regex("""<[A-Za-z0-9_-]+>|%[^%\s<>]+%""")
    private val resolving = ThreadLocal<MutableSet<String>>()

    fun parse(text: String, vararg values: Pair<String, Any>) =
        parse(text, PlaceholderContext(values = mapOf(*values)))

    fun parse(text: String, player: OfflinePlayer, vararg values: Pair<String, Any>) =
        parse(text, PlaceholderContext(offlinePlayer = player, values = mapOf(*values)))

    fun parse(text: String, context: PlaceholderContext): String {
        val session = Session(context)
        return tokens.replace(text) { match ->
            when (val value = session.lookup(match.value)) {
                null -> match.value
                is ComponentLike -> PlainTextFormatter.serialize(value.asComponent())
                else -> value.toString()
            }
        }
    }

    fun parse(component: Component, context: PlaceholderContext): Component {
        val session = Session(context)
        return component.replaceText { builder ->
            builder.match(tokens.toPattern()).condition { match, _, _ ->
                if (session.lookup(match.group()) == null) PatternReplacementResult.CONTINUE
                else PatternReplacementResult.REPLACE
            }.replacement { match, original ->
                when (val value = session.lookup(match.group())) {
                    null -> original
                    is ComponentLike -> value
                    else -> Component.text(value.toString())
                }
            }
        }
    }

    internal fun miniMessage(text: String, context: PlaceholderContext): Component {
        if ('<' !in text && '%' !in text) return MiniMessageFormatter.deserialize(text)
        val session = Session(context)
        val input = if ('%' in text) session.prepare(text) else text
        val theme = context.offlinePlayer?.let { su.funtime.library.text.ThemeTags.provider?.invoke(it.uniqueId) }
        return MiniMessageFormatter.deserialize(input, if (theme == null) session else TagResolver.resolver(theme, session))
    }

    private class Session(private val context: PlaceholderContext) : TagResolver {
        private val external = mutableMapOf<String, String>()
        private val results = mutableMapOf<String, Any?>()

        fun prepare(text: String): String {
            var prefix = "ft_papi_"
            while (text.contains(prefix, ignoreCase = true)) prefix += "_"
            return papi.replace(text) {
                val key = prefix + external.size
                external[key] = it.value
                "<$key>"
            }
        }

        override fun has(name: String): Boolean = name in external ||
            (!MiniMessageFormatter.reserved(name) && (name in context.values ||
                name in context.placeholders || name in PlaceholderRegistry))

        override fun resolve(name: String, arguments: ArgumentQueue, ctx: Context): Tag? {
            if (arguments.hasNext()) return null
            val token = external[name] ?: "<$name>"
            val value = lookup(token) ?: if (name in external) token else return null
            return when (value) {
                is ComponentLike -> Placeholder.component(name, value.asComponent()).tag()
                else -> Placeholder.unparsed(name, value.toString()).tag()
            }
        }

        fun lookup(token: String): Any? {
            if (results.containsKey(token)) return results[token]
            val active = resolving.get() ?: mutableSetOf<String>().also(resolving::set)
            if (!active.add(token)) return null
            try {
                val resolver = if (token.startsWith('%')) PlaceholderAPIResolver else CustomPlaceholderResolver
                val result = resolver.resolve(token.substring(1, token.lastIndex), context)
                val value = if (result is Function0<*>) result.invoke() else result
                results[token] = value
                return value
            } finally {
                active.remove(token)
                if (active.isEmpty()) resolving.remove()
            }
        }
    }
}

