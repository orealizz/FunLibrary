package su.funtime.library.database.provider.impl

import com.mongodb.ConnectionString
import com.mongodb.MongoClientSettings
import com.mongodb.client.MongoClient
import com.mongodb.client.MongoClients
import com.mongodb.client.MongoDatabase
import org.bson.Document
import su.funtime.library.database.DatabaseType
import su.funtime.library.database.provider.DatabaseProvider
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

class MongoDatabaseProvider(uri: String, databaseName: String) : DatabaseProvider {
    override val type = DatabaseType.MONGODB
    private val lifecycle = ReentrantReadWriteLock()
    @Volatile override var isClosed = false
        private set
    private val client: MongoClient
    private val database: MongoDatabase

    init {
        require(databaseName.isNotBlank()) { "Имя базы данных не должно быть пустым" }
        client = MongoClients.create(MongoClientSettings.builder()
            .applyConnectionString(ConnectionString(uri))
            .applyToClusterSettings { it.serverSelectionTimeout(10, TimeUnit.SECONDS) }
            .applyToSocketSettings {
                it.connectTimeout(10, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
            }.build())
        try { database = client.getDatabase(databaseName) }
        catch (failure: Throwable) { client.close(); throw failure }
    }

    fun <T> withDatabase(action: (MongoDatabase) -> T): T = lifecycle.read {
        check(!isClosed) { "База данных закрыта" }
        action(database)
    }

    override fun isHealthy(): Boolean = try {
        withDatabase { it.runCommand(Document("ping", 1)) }
        true
    } catch (_: Exception) { false }

    override fun close() = lifecycle.write {
        if (!isClosed) { isClosed = true; client.close() }
    }
}
