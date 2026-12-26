package su.funtime.library.text.placeholder

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.server.PluginDisableEvent
import org.bukkit.plugin.Plugin
import su.funtime.library.text.format.impl.MiniMessageFormatter
import java.util.concurrent.ConcurrentHashMap

object PlaceholderRegistry : Listener {
    private class Entry(val owner: Plugin?, val resolve: (PlaceholderContext) -> Any?)
    private val entries = ConcurrentHashMap<String, Entry>()
    private val identifier = Regex("[a-z0-9_-]+")
    val names: Set<String> get() = entries.keys.toSet()

    fun register(name: String, owner: Plugin? = null, provider: (PlaceholderContext) -> Any?) {
        val key = name.lowercase()
        require(identifier.matches(key)) { "Некорректное имя плейсхолдера «$name»" }
        require(!MiniMessageFormatter.reserved(key)) { "Имя «$name» занято тегом MiniMessage" }
        entries[key] = Entry(owner, provider)
    }

    fun registerPlayer(name: String, owner: Plugin? = null, provider: (Player) -> Any?) =
        register(name, owner) { context ->
            val player = context.player ?: return@register null
            check(Bukkit.isPrimaryThread()) { "Плейсхолдер игрока «$name» требует основного потока" }
            provider(player)
        }

    operator fun contains(name: String) = entries.containsKey(name.lowercase())
    fun unregister(name: String) = entries.remove(name.lowercase()) != null
    fun clear() = entries.clear()
    fun clear(owner: Plugin) {
        entries.entries.removeIf { it.value.owner === owner }
    }

    @EventHandler
    fun onDisable(event: PluginDisableEvent) = clear(event.plugin)

    internal fun resolve(name: String, context: PlaceholderContext) = entries[name]?.resolve?.invoke(context)
}
