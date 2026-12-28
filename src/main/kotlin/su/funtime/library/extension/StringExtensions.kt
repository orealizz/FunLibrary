package su.funtime.library.extension

import org.bukkit.OfflinePlayer
import su.funtime.library.text.TextFormat
import su.funtime.library.text.TextFormatter
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.text.placeholder.PlaceholderParser

fun String.toComponent(vararg values: Pair<String, Any>) = TextFormatter.miniMessage(this, *values)
fun String.toComponent(player: OfflinePlayer, vararg values: Pair<String, Any>) = TextFormatter.miniMessage(this, player, *values)
fun String.toComponent(context: PlaceholderContext) = TextFormatter.miniMessage(this, context)
fun String.toComponent(format: TextFormat, vararg values: Pair<String, Any>) = TextFormatter.format(this, format, *values)
fun String.toLegacyComponent(vararg values: Pair<String, Any>) = TextFormatter.legacy(this, *values)
fun String.toLegacyComponent(player: OfflinePlayer, vararg values: Pair<String, Any>) = TextFormatter.legacy(this, player, *values)
fun String.parsePlaceholders(vararg values: Pair<String, Any>) = PlaceholderParser.parse(this, *values)
fun String.parsePlaceholders(player: OfflinePlayer, vararg values: Pair<String, Any>) =
    PlaceholderParser.parse(this, player, *values)
fun String.parsePlaceholders(context: PlaceholderContext) = PlaceholderParser.parse(this, context)
fun String.component(player: OfflinePlayer, vararg values: Pair<String, Any>) = toComponent(player, *values)
