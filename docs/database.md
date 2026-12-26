# База данных

DatabaseManager владеет зарегистрированными провайдерами и ограниченным пулом I/O.
FunLibrary создаёт менеджер при включении и закрывает при отключении.
Другой плагин может владеть собственным менеджером и закрывать его в onDisable.
Создание провайдеров тоже выполняйте вне серверного потока: Hikari открывает соединения в конструкторе.
Регистрация передаёт владение только при успехе; при ошибке регистрации закройте созданный провайдер самостоятельно.

## SQLite без DAO

```kotlin
val database = manager.register("players", SQLiteDatabaseProvider(dataFolder.toPath().resolve("players.db")))
manager.submit(database) { db ->
    db.execute("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, coins INTEGER NOT NULL)")
}.thenCompose {
    manager.submit(database) { db ->
        db.execute("INSERT INTO players (uuid, coins) VALUES (?, ?) ON CONFLICT(uuid) DO UPDATE SET coins = excluded.coins", uuid.toString(), 100)
        db.query("SELECT coins FROM players WHERE uuid = ?", uuid.toString()) { row -> row.getInt("coins") }.singleOrNull()
    }
}.whenComplete { coins, failure ->
}
```

Здесь manager — DatabaseManager, dataFolder — каталог плагина, uuid — UUID игрока.
Используйте thenCompose для зависимых операций: порядок отправки при нескольких потоках не гарантирует порядок завершения.
Методы провайдеров блокирующие; submit возвращает CompletableFuture и не выполняет запросы в вызывающем потоке даже при переполнении очереди.
Не вызывайте join/get на серверном потоке. Отмена future не прерывает уже выполняющийся запрос.

## MySQL

MySQLDatabaseProvider("jdbc:mysql://localhost:3306/game", username, password, maximumPoolSize = 8).
Настройки TLS передавайте в JDBC URL в соответствии с сервером; провайдер не отключает проверку TLS.
SQL синтаксис зависит от СУБД; SQLite ON CONFLICT не переносится в MySQL автоматически.
Значения передавайте параметрами ?, имена таблиц и столбцов задавайте в коде.
Не сохраняйте пароли и URI с паролями в репозитории и не выводите их в журнал.

## Транзакции

В manager.submit(database) вызывайте db.transaction { connection -> ... }.
Все операции транзакции выполняйте через переданный connection с prepareStatement(...).use { ... }.
Успех вызывает commit, исключение — rollback; ошибка rollback сохраняется как suppressed.
Не вызывайте db.execute/query/transaction из transaction: это другое соединение, а SQLite имеет пул из одного соединения.
Не возвращайте Connection, Statement, ResultSet или ленивое чтение за границы callback.

## MongoDB

MongoDatabaseProvider(uri, databaseName) регистрируется в том же менеджере.
В submit используйте provider.withDatabase { db -> ... } и стандартные коллекции MongoDB.
Курсоры закрывайте через use внутри callback; возвращайте материализованные результаты.
SQL API для MongoDB отсутствует; withDatabase не создаёт MongoDB-транзакцию.

## Завершение и ошибки

close прекращает приём работы, ждёт до 30 секунд и закрывает провайдеры.
При таймауте или прерывании провайдеры остаются открытыми: устраните зависшую операцию и повторите close.
Закрывать менеджер из его callback запрещено. Не закрывайте провайдеры внутри callback.
Каждый future необходимо обработать: ошибки запросов и отказ очереди завершают его исключительно.
SQLite использует WAL, foreign_keys и busy_timeout=5000, размер пула равен одному.
Изменение схемы и предметные запросы остаются ответственностью использующего библиотеку плагина.
