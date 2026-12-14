package su.funtime.library.utility.extensions

import org.bukkit.entity.Player
import su.funtime.library.utility.text.TextFormat
import su.funtime.library.utility.text.TextUtility

fun Player.sendFormatted(message: String, format: TextFormat = TextFormat.MINI_MESSAGE) {
    sendMessage(TextUtility.format(message, format))
}
