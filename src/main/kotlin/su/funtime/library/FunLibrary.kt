package su.funtime.library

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

    override fun onEnable() {
        databaseManager = DatabaseManager()
        asyncScheduler = AsyncScheduler()
        scheduleManager = ScheduleManager(
            this,
            asyncScheduler
        )
        log.info("FunLibrary включена")
    }

    override fun onDisable() {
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
