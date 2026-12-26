package su.funtime.library.database

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import su.funtime.library.database.provider.impl.SQLiteDatabaseProvider
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import java.util.concurrent.CountDownLatch

class DatabaseTest {
    @TempDir lateinit var directory: Path

    @Test fun persistenceAndRollback() {
        val file = directory.resolve("nested/test.db")
        SQLiteDatabaseProvider(file).use { db ->
            db.execute("CREATE TABLE players (name TEXT PRIMARY KEY, coins INTEGER NOT NULL)")
            db.execute("INSERT INTO players VALUES (?, ?)", "O'Reilly", 10)
            assertThrows(IllegalStateException::class.java) {
                db.transaction { connection ->
                    connection.prepareStatement("UPDATE players SET coins = ?").use {
                        it.setInt(1, 50)
                        it.executeUpdate()
                    }
                    error("Проверка отката транзакции")
                }
            }
            assertEquals(listOf(10), db.query("SELECT coins FROM players WHERE name = ?", "O'Reilly") { it.getInt(1) })
            db.transaction { connection ->
                connection.createStatement().use { it.executeUpdate("UPDATE players SET coins = 20") }
            }
            assertTrue(db.isHealthy())
        }
        SQLiteDatabaseProvider(file).use { db ->
            assertEquals(listOf(20), db.query("SELECT coins FROM players") { it.getInt(1) })
        }
    }

    @Test fun shutdownDrainsAcceptedWritesAndRejectsNewWork() {
        val manager = DatabaseManager(1, 8)
        val db = manager.register("test", SQLiteDatabaseProvider(directory.resolve("queue.db")))
        db.execute("CREATE TABLE entries (id INTEGER)")
        val writes = (1..8).map { id -> manager.submit(db) { it.execute("INSERT INTO entries VALUES (?)", id) } }
        manager.close()
        writes.forEach { assertEquals(1, it.get(2, TimeUnit.SECONDS)) }
        assertTrue(db.isClosed)
        assertTrue(manager.submit(db) { it.isHealthy() }.isCompletedExceptionally)
        SQLiteDatabaseProvider(directory.resolve("queue.db")).use {
            assertEquals(listOf(8), it.query("SELECT COUNT(*) FROM entries") { row -> row.getInt(1) })
        }
        manager.close()
    }

    @Test fun queueSaturationIsExceptionalAndWorkerCannotCloseManager() {
        val manager = DatabaseManager(1, 1)
        val db = manager.register("test", SQLiteDatabaseProvider(directory.resolve("bounded.db")))
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        try {
            val running = manager.submit(db) { started.countDown(); check(release.await(5, TimeUnit.SECONDS)) { "Не получен сигнал продолжения задачи за 5 секунд" } }
            assertTrue(started.await(5, TimeUnit.SECONDS))
            val queued = manager.submit(db) { assertThrows(IllegalStateException::class.java) { manager.close() }; true }
            assertTrue(manager.submit(db) { true }.isCompletedExceptionally)
            release.countDown()
            running.get(5, TimeUnit.SECONDS)
            assertTrue(queued.get(5, TimeUnit.SECONDS))
        } finally { release.countDown(); manager.close() }
    }
}
