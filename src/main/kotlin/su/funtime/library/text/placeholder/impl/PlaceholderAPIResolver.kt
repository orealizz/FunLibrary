package su.funtime.library.text.placeholder.impl

import me.clip.placeholderapi.PlaceholderAPI
import org.bukkit.Bukkit
import org.bukkit.Server
import su.funtime.library.text.TextFormat
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.text.placeholder.PlaceholderResolver

object PlaceholderAPIResolver : PlaceholderResolver {
    override fun resolve(name: String, context: PlaceholderContext): Any? {
        val server: Server? = Bukkit.getServer()
        if (server == null) return null
        check(server.isPrimaryThread) { "PlaceholderAPI требует основного потока сервера" }
        if (!server.pluginManager.isPluginEnabled("PlaceholderAPI")) return null
        val input = "%$name%"
        val result = PlaceholderAPI.setPlaceholders(context.offlinePlayer, input)
        if (result == input) return null
        return if (context.papiFormat == TextFormat.PLAIN) result else context.papiFormat.formatter.deserialize(result)
    }
}
