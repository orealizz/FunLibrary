package su.funtime.library.database

import su.funtime.library.database.provider.DatabaseProvider
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger

class DatabaseManager(threads: Int = 4, queueCapacity: Int = 1024) : AutoCloseable {
    private val providers = linkedMapOf<String, DatabaseProvider>()
    private val executor: ThreadPoolExecutor
    private var accepting = true
    private val worker = ThreadLocal.withInitial { false }

    init {
        require(threads > 0) { "Количество потоков должно быть больше нуля" }
        require(queueCapacity > 0) { "Вместимость очереди должна быть больше нуля" }
        val counter = AtomicInteger()
        executor = ThreadPoolExecutor(threads, threads, 30, TimeUnit.SECONDS,
            ArrayBlockingQueue(queueCapacity), ThreadFactory { task ->
                Thread(task, "FunLibrary-Database-${counter.incrementAndGet()}").apply { isDaemon = true }
            }, ThreadPoolExecutor.AbortPolicy())
    }

    @Synchronized fun <P : DatabaseProvider> register(name: String, provider: P): P {
        check(accepting) { "Менеджер баз данных закрывается" }
        require(name.isNotBlank()) { "Имя базы данных не должно быть пустым" }
        require(name !in providers) { "База данных уже зарегистрирована: $name" }
        require(providers.values.none { it === provider }) { "Провайдер уже зарегистрирован" }
        check(!provider.isClosed) { "Провайдер закрыт" }
        providers[name] = provider
        return provider
    }

    @Synchronized fun <P : DatabaseProvider, T> submit(provider: P, action: (P) -> T): CompletableFuture<T> {
        val future = CompletableFuture<T>()
        if (!accepting || providers.values.none { it === provider }) {
            future.completeExceptionally(IllegalStateException("Провайдер не зарегистрирован или менеджер баз данных закрывается"))
            return future
        }
        try {
            executor.execute {
                if (!future.isCancelled) {
                    worker.set(true)
                    try { future.complete(action(provider)) }
                    catch (failure: Throwable) { future.completeExceptionally(failure) }
                    finally { worker.remove() }
                }
            }
        } catch (rejected: RejectedExecutionException) { future.completeExceptionally(rejected) }
        return future
    }

    override fun close() {
        check(!worker.get()) { "Нельзя закрывать менеджер из задачи базы данных" }
        synchronized(this) {
            accepting = false
            executor.shutdown()
        }
        try {
            check(executor.awaitTermination(30, TimeUnit.SECONDS)) {
                "Задачи базы данных не завершились за 30 секунд; провайдеры остаются открытыми"
            }
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IllegalStateException("Ожидание завершения задач базы данных прервано", interrupted)
        }
        synchronized(this) {
            var failure: Throwable? = null
            val iterator = providers.values.iterator()
            while (iterator.hasNext()) {
                try { iterator.next().close(); iterator.remove() }
                catch (error: Throwable) {
                    if (failure == null) failure = error else failure.addSuppressed(error)
                }
            }
            failure?.let { throw it }
        }
    }
}
