package su.funtime.library.extension

import org.bukkit.command.CommandSender
import su.funtime.library.text.TextFormat
import su.funtime.library.text.TextFormatter
import su.funtime.library.text.placeholder.PlaceholderContext

fun CommandSender.sendFormatted(message: String, vararg values: Pair<String, Any>) =
    sendFormatted(message, TextFormat.MINI_MESSAGE, *values)

fun CommandSender.sendFormatted(message: String, format: TextFormat, vararg values: Pair<String, Any>) {
    sendMessage(TextFormatter.format(message, format, PlaceholderContext(sender = this, values = mapOf(*values))))
}
