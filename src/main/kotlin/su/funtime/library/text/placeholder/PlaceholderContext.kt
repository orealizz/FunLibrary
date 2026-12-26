package su.funtime.library.text.placeholder

import org.bukkit.OfflinePlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import su.funtime.library.text.TextFormat

class PlaceholderContext(
    player: Player? = null,
    values: Map<String, Any> = emptyMap(),
    offlinePlayer: OfflinePlayer? = null,
    sender: CommandSender? = null,
    val data: Map<String, Any> = emptyMap(),
    placeholders: Map<String, (PlaceholderContext) -> Any?> = emptyMap(),
    val papiFormat: TextFormat = TextFormat.PLAIN
) {
    val player = player ?: sender as? Player ?: offlinePlayer as? Player
    val offlinePlayer = this.player ?: offlinePlayer
    val sender = sender ?: this.player
    val values = values.mapKeys { it.key.lowercase() }
    val placeholders = placeholders.mapKeys { it.key.lowercase() }

    init {
        require(papiFormat != TextFormat.JSON) { "Для PlaceholderAPI доступны обычный текст, Legacy и MiniMessage" }
    }

    companion object {
        internal val empty = PlaceholderContext()
    }
}
