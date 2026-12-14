package su.funtime.library.database.provider

import com.zaxxer.hikari.HikariDataSource
import java.sql.Connection
import java.sql.ResultSet
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

abstract class SQLDatabaseProvider protected constructor(
    private val dataSource: HikariDataSource
) : DatabaseProvider {
    private val lifecycle = ReentrantReadWriteLock()
    override val isClosed: Boolean get() = dataSource.isClosed

    fun <T> withConnection(action: (Connection) -> T): T = lifecycle.read {
        check(!isClosed) { "База данных закрыта" }
        dataSource.connection.use(action)
    }

    fun execute(sql: String, vararg parameters: Any?): Int = withConnection { connection ->
        connection.prepareStatement(sql).use { statement ->
            parameters.forEachIndexed { index, value -> statement.setObject(index + 1, value) }
            statement.executeUpdate()
        }
    }

    fun <T> query(sql: String, vararg parameters: Any?, mapper: (ResultSet) -> T): List<T> =
        withConnection { connection ->
            connection.prepareStatement(sql).use { statement ->
                parameters.forEachIndexed { index, value -> statement.setObject(index + 1, value) }
                statement.executeQuery().use { rows ->
                    buildList { while (rows.next()) add(mapper(rows)) }
                }
            }
        }

    fun <T> transaction(action: (Connection) -> T): T = withConnection { connection ->
        connection.autoCommit = false
        try {
            val result = action(connection)
            connection.commit()
            result
        } catch (failure: Throwable) {
            try { connection.rollback() } catch (rollback: Throwable) { failure.addSuppressed(rollback) }
            throw failure
        }
    }

    override fun isHealthy(): Boolean = try {
        withConnection { it.isValid(3) }
    } catch (_: Exception) { false }

    override fun close() = lifecycle.write { dataSource.close() }
}
