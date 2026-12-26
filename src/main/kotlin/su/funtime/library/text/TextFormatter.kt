package su.funtime.library.text

import net.kyori.adventure.text.Component
import org.bukkit.OfflinePlayer
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.text.placeholder.PlaceholderParser

object TextFormatter {
    fun format(
        text: String,
        format: TextFormat = TextFormat.MINI_MESSAGE,
        context: PlaceholderContext = PlaceholderContext.empty
    ): Component {
        if (format == TextFormat.MINI_MESSAGE) return PlaceholderParser.miniMessage(text, context)
        val component = format.formatter.deserialize(text)
        return if ('<' in text || '%' in text || format == TextFormat.JSON) PlaceholderParser.parse(component, context)
        else component
    }

    fun format(text: String, format: TextFormat, vararg values: Pair<String, Any>) =
        format(text, format, PlaceholderContext(values = mapOf(*values)))

    fun format(text: String, format: TextFormat, player: OfflinePlayer, vararg values: Pair<String, Any>) =
        format(text, format, PlaceholderContext(offlinePlayer = player, values = mapOf(*values)))

    fun format(text: String, context: PlaceholderContext) = miniMessage(text, context)
    fun format(text: String, player: OfflinePlayer, vararg values: Pair<String, Any>) = miniMessage(text, player, *values)
    fun format(text: String, vararg values: Pair<String, Any>) = miniMessage(text, *values)

    fun serialize(component: Component, format: TextFormat = TextFormat.MINI_MESSAGE) = format.formatter.serialize(component)

    fun trusted(text: String, format: TextFormat = TextFormat.MINI_MESSAGE) = format.formatter.deserialize(text)

    fun miniMessage(text: String) = format(text, TextFormat.MINI_MESSAGE, PlaceholderContext.empty)
    fun miniMessage(text: String, context: PlaceholderContext) = format(text, TextFormat.MINI_MESSAGE, context)
    fun miniMessage(text: String, player: OfflinePlayer, vararg values: Pair<String, Any>) =
        format(text, TextFormat.MINI_MESSAGE, player, *values)
    fun miniMessage(text: String, vararg values: Pair<String, Any>) = format(text, TextFormat.MINI_MESSAGE, *values)

    fun legacy(text: String) = format(text, TextFormat.LEGACY, PlaceholderContext.empty)
    fun legacy(text: String, context: PlaceholderContext) = format(text, TextFormat.LEGACY, context)
    fun legacy(text: String, player: OfflinePlayer, vararg values: Pair<String, Any>) =
        format(text, TextFormat.LEGACY, player, *values)
    fun legacy(text: String, vararg values: Pair<String, Any>) = format(text, TextFormat.LEGACY, *values)

    fun plain(text: String) = format(text, TextFormat.PLAIN, PlaceholderContext.empty)
    fun plain(text: String, context: PlaceholderContext) = format(text, TextFormat.PLAIN, context)
    fun plain(text: String, player: OfflinePlayer, vararg values: Pair<String, Any>) =
        format(text, TextFormat.PLAIN, player, *values)
    fun plain(text: String, vararg values: Pair<String, Any>) = format(text, TextFormat.PLAIN, *values)

    fun json(text: String) = format(text, TextFormat.JSON, PlaceholderContext.empty)
    fun json(text: String, context: PlaceholderContext) = format(text, TextFormat.JSON, context)
    fun json(text: String, player: OfflinePlayer, vararg values: Pair<String, Any>) =
        format(text, TextFormat.JSON, player, *values)
    fun json(text: String, vararg values: Pair<String, Any>) = format(text, TextFormat.JSON, *values)
}
