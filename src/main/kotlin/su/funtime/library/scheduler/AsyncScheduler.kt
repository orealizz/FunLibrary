package su.funtime.library.scheduler

import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger

class AsyncScheduler @JvmOverloads constructor(
    threads: Int = Runtime.getRuntime()
        .availableProcessors()
        .coerceIn(2, 8),
    queueCapacity: Int = 4096
) : AutoCloseable {

    private val threadCounter = AtomicInteger()

    private val executor = ThreadPoolExecutor(
        threads,
        threads,
        30L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(queueCapacity),
        ThreadFactory { runnable ->
            Thread(
                runnable,
                "FunLibs-Async-${threadCounter.incrementAndGet()}"
            ).apply {
                isDaemon = true
            }
        },
        ThreadPoolExecutor.AbortPolicy()
    ).apply {
        allowCoreThreadTimeOut(true)
    }

    fun execute(task: Runnable) {
        executor.execute(task)
    }

    fun run(task: () -> Unit): CompletableFuture<Void> {
        return CompletableFuture.runAsync(
            Runnable(task),
            executor
        )
    }

    fun <T> supply(task: () -> T): CompletableFuture<T> {
        return CompletableFuture.supplyAsync(
            { task() },
            executor
        )
    }

    val activeTasks: Int
        get() = executor.activeCount

    val queuedTasks: Int
        get() = executor.queue.size

    val completedTasks: Long
        get() = executor.completedTaskCount

    val isShutdown: Boolean
        get() = executor.isShutdown

    override fun close() {
        executor.shutdown()
    }
}