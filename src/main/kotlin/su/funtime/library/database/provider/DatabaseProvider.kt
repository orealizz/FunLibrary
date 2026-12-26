package su.funtime.library.database.provider

import su.funtime.library.database.DatabaseType

interface DatabaseProvider : AutoCloseable {
    val type: DatabaseType
    val isClosed: Boolean
    fun isHealthy(): Boolean
}
