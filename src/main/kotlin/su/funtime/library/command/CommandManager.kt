package su.funtime.library.command

import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import su.funtime.library.scheduler.annotation.SyncOperation

class CommandManager(private val plugin: JavaPlugin) : AutoCloseable {
    private val bindings = mutableMapOf<String, CommandRegistry>()
    private val map get() = plugin.server.commandMap
    private var refresh: BukkitTask? = null

    @SyncOperation
    fun register(vararg commands: AbstractCommand) {
        check(plugin.server.isPrimaryThread) { "Регистрировать команды можно только в основном потоке" }
        check(plugin.isEnabled) { "Плагин отключён" }
        for (command in commands) {
            val registry = CommandRegistry(plugin, command)
            bindings.remove(command.name)?.let(::detach)
            bindings[command.name] = registry
            map.register(plugin.name.lowercase(), registry)
            updatePlayers()
        }
    }

    @SyncOperation
    fun unregister(name: String): Boolean {
        check(plugin.server.isPrimaryThread) { "Удалять команды можно только в основном потоке" }
        detach(bindings.remove(name) ?: return false)
        updatePlayers()
        return true
    }

    private fun detach(command: CommandRegistry) {
        val known = map.knownCommands
        val keys = known.filterValues { it === command }.keys
        for (key in keys) known.remove(key)
        command.unregister(map)
    }

    private fun updatePlayers() {
        if (refresh != null || !plugin.isEnabled) return
        refresh = plugin.server.scheduler.runTask(plugin, Runnable {
            refresh = null
            plugin.server.onlinePlayers.forEach { it.updateCommands() }
        })
    }

    @SyncOperation
    override fun close() {
        check(plugin.server.isPrimaryThread) { "Удалять команды можно только в основном потоке" }
        refresh?.cancel()
        refresh = null
        bindings.values.forEach(::detach)
        bindings.clear()
    }
}
