package su.funtime.library.extension

import org.bukkit.inventory.meta.ItemMeta
import su.funtime.library.text.TextFormat
import su.funtime.library.text.TextFormatter

fun ItemMeta.name(text: String, format: TextFormat = TextFormat.MINI_MESSAGE) =
    customName(TextFormatter.format(text, format))

fun ItemMeta.lore(vararg lines: String, format: TextFormat = TextFormat.MINI_MESSAGE) =
    lore(lines.map { TextFormatter.format(it, format) })
