package su.funtime.library.hook

import net.luckperms.api.LuckPerms
import net.milkbowl.vault.economy.Economy
import org.bukkit.event.EventHandler
import org.bukkit.event.HandlerList
import org.bukkit.event.Listener
import org.bukkit.event.server.PluginDisableEvent
import org.bukkit.event.server.PluginEnableEvent
import org.bukkit.event.server.ServiceRegisterEvent
import org.bukkit.event.server.ServiceUnregisterEvent
import org.bukkit.plugin.Plugin
import su.funtime.library.FunLibrary
import su.funtime.library.hook.impl.LuckPermsHook
import su.funtime.library.hook.impl.VaultHook
import su.funtime.library.hook.impl.hologram.type.DecentHologramsHook
import su.funtime.library.hook.impl.hologram.type.FancyHologramsHook
import su.funtime.library.hook.impl.hologram.HologramHook

class HookManager(private val plugin: FunLibrary) : Listener, AutoCloseable {
    var funItems: FunItemsHook? = null
        private set
    var funLoots: FunLootsHook? = null
        private set
    var funEco: FunEcoHook? = null
        private set
    var permissions: PermissionsHook? = null
        private set
    var economy: EconomyHook? = null
        private set
    var decent: HologramHook? = null
        private set
    var fancy: HologramHook? = null
        private set
    val holograms: HologramHook? get() = decent ?: fancy

    internal fun start() {
        plugin.server.pluginManager.registerEvents(this, plugin)
        plugin.server.pluginManager.plugins.filter { it.isEnabled }.forEach(::connect)
    }

    private fun connect(target: Plugin) {
        when (target.name) {
            "FunItems" -> funItems = load(target.name) { FunItemsHook() }
            "FunLoots" -> funLoots = load(target.name) { FunLootsHook() }
            "FunEco" -> funEco = load(target.name) {
                plugin.server.servicesManager.load(su.funtime.eco.api.FunEcoAPI::class.java)?.let(::FunEcoHook)
            }
            "LuckPerms" -> permissions = load(target.name) {
                plugin.server.servicesManager.load(LuckPerms::class.java)?.let { LuckPermsHook(it, plugin.log) }
            }
            "Vault" -> economy = load(target.name) {
                plugin.server.servicesManager.load(Economy::class.java)?.let { VaultHook(it) }
            }
            "DecentHolograms" -> decent = decent ?: load(target.name) { DecentHologramsHook(target) }
            "FancyHolograms" -> fancy = fancy ?: load(target.name) { FancyHologramsHook() }
        }
    }

    private fun <T> load(name: String, action: () -> T?): T? = try {
        action()
    } catch (error: Throwable) {
        if (error !is Exception && error !is LinkageError) throw error
        plugin.log.error("Ошибка интеграции с $name", error)
        null
    }

    private fun refresh(service: String) {
        val name = when (service) {
            "su.funtime.eco.api.FunEcoAPI" -> "FunEco"
            "net.luckperms.api.LuckPerms" -> "LuckPerms"
            "net.milkbowl.vault.economy.Economy" -> "Vault"
            else -> return
        }
        plugin.server.pluginManager.getPlugin(name)?.takeIf { it.isEnabled }?.let(::connect)
    }

    @EventHandler
    fun registered(event: ServiceRegisterEvent) = refresh(event.provider.service.name)

    @EventHandler
    fun unregistered(event: ServiceUnregisterEvent) = refresh(event.provider.service.name)

    @EventHandler
    fun enabled(event: PluginEnableEvent) = connect(event.plugin)

    @EventHandler
    fun disabled(event: PluginDisableEvent) {
        when (event.plugin.name) {
            "FunItems" -> funItems = null
            "FunLoots" -> funLoots = null
            "FunEco" -> funEco = null
            "LuckPerms" -> permissions = null
            "Vault" -> economy = null
            "DecentHolograms" -> decent = null
            "FancyHolograms" -> fancy = null
        }
    }

    override fun close() {
        HandlerList.unregisterAll(this)
        load("DecentHolograms") { decent?.close() }
        load("FancyHolograms") { fancy?.close() }
        funItems = null
        funLoots = null
        funEco = null
        permissions = null
        economy = null
        decent = null
        fancy = null
    }
}
