package su.funtime.library

import org.bukkit.plugin.java.JavaPlugin
import su.funtime.libs.scheduler.AsyncScheduler
import su.funtime.libs.scheduler.ScheduleManager

class FunLibrary : JavaPlugin() {
    lateinit var asyncScheduler: AsyncScheduler
        private set

    lateinit var scheduleManager: ScheduleManager
        private set

    override fun onEnable() {
        asyncScheduler = AsyncScheduler()
        scheduleManager = ScheduleManager(
            this,
            asyncScheduler
        )
    }

    override fun onDisable() {
        scheduleManager.cancelAll()
        asyncScheduler.close()
    }
}
