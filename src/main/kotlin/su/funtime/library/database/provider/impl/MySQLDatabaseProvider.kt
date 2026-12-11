package su.funtime.library.database.provider.impl

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import su.funtime.library.database.DatabaseType
import su.funtime.library.database.provider.SQLDatabaseProvider

class MySQLDatabaseProvider(
    jdbcUrl: String,
    username: String,
    password: String,
    maximumPoolSize: Int = 8
) : SQLDatabaseProvider(HikariDataSource(HikariConfig().apply {
    require(jdbcUrl.startsWith("jdbc:mysql://")) { "Ожидался JDBC URL для MySQL" }
    require(maximumPoolSize > 0) { "Максимальный размер пула должен быть больше нуля" }
    this.jdbcUrl = jdbcUrl
    this.username = username
    this.password = password
    driverClassName = "com.mysql.cj.jdbc.Driver"
    this.maximumPoolSize = maximumPoolSize
    minimumIdle = 1
    connectionTimeout = 10_000
    validationTimeout = 3_000
    addDataSourceProperty("connectTimeout", "10000")
    addDataSourceProperty("socketTimeout", "30000")
    addDataSourceProperty("cachePrepStmts", "true")
    addDataSourceProperty("prepStmtCacheSize", "250")
    addDataSourceProperty("prepStmtCacheSqlLimit", "2048")
})) {
    override val type = DatabaseType.MYSQL
}
