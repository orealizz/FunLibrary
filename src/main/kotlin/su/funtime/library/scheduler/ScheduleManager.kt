package su.funtime.library.scheduler

import org.bukkit.Bukkit
import org.bukkit.plugin.Plugin
import org.bukkit.scheduler.BukkitTask
import java.util.concurrent.CompletableFuture

class ScheduleManager(
    private val plugin: Plugin,
    private val asyncScheduler: AsyncScheduler
) {

    private val scheduler = plugin.server.scheduler

    fun sync(task: () -> Unit) {
        if (Bukkit.isPrimaryThread()) {
            task()
        } else {
            scheduler.runTask(plugin, Runnable(task))
        }
    }

    fun async(task: () -> Unit): CompletableFuture<Void> {
        return asyncScheduler.run(task)
    }

    fun <T> supplyAsync(task: () -> T): CompletableFuture<T> {
        return asyncScheduler.supply(task)
    }

    fun <T> supplySync(task: () -> T): CompletableFuture<T> {
        val future = CompletableFuture<T>()

        try {
            sync {
                try {
                    future.complete(task())
                } catch (throwable: Throwable) {
                    future.completeExceptionally(throwable)
                }
            }
        } catch (throwable: Throwable) {
            future.completeExceptionally(throwable)
        }

        return future
    }

    fun later(
        delay: Long,
        task: () -> Unit
    ): BukkitTask {
        return scheduler.runTaskLater(
            plugin,
            Runnable(task),
            delay
        )
    }

    fun laterAsync(
        delay: Long,
        task: () -> Unit
    ): BukkitTask {
        return scheduler.runTaskLaterAsynchronously(
            plugin,
            Runnable(task),
            delay
        )
    }

    fun timer(
        delay: Long,
        period: Long,
        task: () -> Unit
    ): BukkitTask {
        return scheduler.runTaskTimer(
            plugin,
            Runnable(task),
            delay,
            period
        )
    }

    fun timerAsync(
        delay: Long,
        period: Long,
        task: () -> Unit
    ): BukkitTask {
        return scheduler.runTaskTimerAsynchronously(
            plugin,
            Runnable(task),
            delay,
            period
        )
    }

    fun cancelAll() {
        scheduler.cancelTasks(plugin)
    }

    val isSync: Boolean
        get() = Bukkit.isPrimaryThread()

    val isAsync: Boolean
        get() = !Bukkit.isPrimaryThread()
}