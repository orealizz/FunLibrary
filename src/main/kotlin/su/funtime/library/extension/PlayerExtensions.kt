package su.funtime.library.extension

import net.kyori.adventure.title.Title
import org.bukkit.entity.Player
import su.funtime.library.text.TextFormatter
import su.funtime.library.text.placeholder.PlaceholderContext
import java.time.Duration

fun Player.sendActionBarFormatted(message: String, vararg values: Pair<String, Any>) {
    sendActionBar(TextFormatter.miniMessage(message, this, *values))
}

fun Player.sendTitleFormatted(
    title: String,
    subtitle: String = "",
    vararg values: Pair<String, Any>,
    fadeIn: Duration = Title.DEFAULT_TIMES.fadeIn(),
    stay: Duration = Title.DEFAULT_TIMES.stay(),
    fadeOut: Duration = Title.DEFAULT_TIMES.fadeOut()
) {
    require(!fadeIn.isNegative && !stay.isNegative && !fadeOut.isNegative) { "Время показа не может быть отрицательным" }
    val context = PlaceholderContext(player = this, values = mapOf(*values))
    showTitle(Title.title(
        TextFormatter.miniMessage(title, context),
        TextFormatter.miniMessage(subtitle, context),
        Title.Times.times(fadeIn, stay, fadeOut)
    ))
}
