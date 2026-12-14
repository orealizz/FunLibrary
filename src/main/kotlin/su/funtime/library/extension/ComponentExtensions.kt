package su.funtime.library.extension

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import su.funtime.library.text.TextFormat
import su.funtime.library.text.TextFormatter

fun Component.toPlain() = TextFormatter.serialize(this, TextFormat.PLAIN)
fun Component.toLegacy() = TextFormatter.serialize(this, TextFormat.LEGACY)
fun Component.toMiniMessage() = TextFormatter.serialize(this, TextFormat.MINI_MESSAGE)
fun Component.toJson() = TextFormatter.serialize(this, TextFormat.JSON)

fun Component.withoutItalic(): Component =
    decoration(TextDecoration.ITALIC, false).children(children().map { it.withoutItalic() })

private val disabled = TextDecoration.entries.associateWith { TextDecoration.State.FALSE }
fun Component.withoutDecorations(): Component =
    decorations(disabled).children(children().map { it.withoutDecorations() })
