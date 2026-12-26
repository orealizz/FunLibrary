package su.funtime.library

import su.funtime.library.configuration.ConfigurationManager
import su.funtime.library.expression.ExpressionEngine
import su.funtime.library.hook.HookManager
import su.funtime.library.game.item.ItemRegistry
import su.funtime.library.game.entity.EntityRegistry
import su.funtime.library.game.entity.EntitySpawner
import su.funtime.library.configuration.MainConfig
import su.funtime.library.text.TextFormatter
import su.funtime.library.text.placeholder.PlaceholderRegistry
import su.funtime.library.command.CommandManager
import su.funtime.library.command.impl.PluginCommand
import org.bukkit.plugin.java.JavaPlugin
import su.funtime.library.database.DatabaseManager
import su.funtime.library.utility.LoggerUtility
import su.funtime.library.scheduler.AsyncScheduler
import su.funtime.library.scheduler.ScheduleManager

class FunLibrary : JavaPlugin() {
    val log by lazy { LoggerUtility(slF4JLogger) }

    lateinit var asyncScheduler: AsyncScheduler
        private set

    lateinit var scheduleManager: ScheduleManager
        private set

    lateinit var databaseManager: DatabaseManager
        private set

    val expressionEngine = ExpressionEngine()
    val itemRegistry by lazy { ItemRegistry(expressionEngine, dataFolder.toPath().resolve("items.yml")) }
    val entityRegistry by lazy { EntityRegistry(expressionEngine, itemRegistry, dataFolder.toPath().resolve("entities.yml"), configs.factory) }
    val entitySpawner by lazy { EntitySpawner(scheduleManager) }
    val configs by lazy { ConfigurationManager(this) }
    val mainConfig by lazy { configs.load<MainConfig>() }
    val hooks = HookManager(this)
    val commandManager = CommandManager(this)

    override fun onEnable() {
        val settings = mainConfig
        server.pluginManager.registerEvents(PlaceholderRegistry, this)
        PlaceholderRegistry.register("prefix", this) { TextFormatter.trusted(settings.value.messages.prefix) }
        PlaceholderRegistry.registerPlayer("nick", this) { it.name }
        PlaceholderRegistry.registerPlayer("level", this) { it.level }
        PlaceholderRegistry.registerPlayer("health", this) { it.health }
        databaseManager = DatabaseManager()
        asyncScheduler = AsyncScheduler()
        scheduleManager = ScheduleManager(
            this,
            asyncScheduler
        )
        hooks.start()
        if (dataFolder.resolve("items.yml").isFile) {
            itemRegistry.reload().onFailure { log.error("Не удалось загрузить шаблоны предметов", it) }
        }
        if (dataFolder.resolve("entities.yml").isFile) {
            entityRegistry.reload().onFailure { log.error("Не удалось загрузить шаблоны сущностей", it) }
        }
        commandManager.register(PluginCommand(this))
        log.info("FunLibrary включена")
    }

    override fun onDisable() {
        PlaceholderRegistry.clear()
        hooks.close()
        commandManager.close()
        try {
            if (::databaseManager.isInitialized) databaseManager.close()
        } catch (exception: Exception) {
            log.error("Не удалось закрыть базу данных:", exception)
        } finally {
            if (::scheduleManager.isInitialized) scheduleManager.cancelAll()
            if (::asyncScheduler.isInitialized) asyncScheduler.close()
        }
        log.info("FunLibrary отключена")
    }
}
