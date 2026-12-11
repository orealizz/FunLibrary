package su.funtime.library.database.provider.impl

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import su.funtime.library.database.DatabaseType
import su.funtime.library.database.provider.SQLDatabaseProvider
import java.nio.file.Files
import java.nio.file.Path

class SQLiteDatabaseProvider(file: Path) : SQLDatabaseProvider(createDataSource(file)) {
    override val type = DatabaseType.SQLITE

    companion object {
        private fun createDataSource(file: Path): HikariDataSource {
            val path = file.toAbsolutePath().normalize()
            Files.createDirectories(path.parent)
            return HikariDataSource(HikariConfig().apply {
                jdbcUrl = "jdbc:sqlite:$path"
                driverClassName = "org.sqlite.JDBC"
                maximumPoolSize = 1
                minimumIdle = 1
                connectionTimeout = 10_000
                validationTimeout = 3_000
                addDataSourceProperty("foreign_keys", "true")
                addDataSourceProperty("journal_mode", "WAL")
                addDataSourceProperty("busy_timeout", "5000")
            })
        }
    }
}
