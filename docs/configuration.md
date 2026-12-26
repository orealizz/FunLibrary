# Конфигурации FunLibrary

В FunLibrary доступен `plugin.configs`. В другом плагине создай один `ConfigurationManager(this)` в `onEnable`, чтобы пути отсчитывались от его папки данных.

```kotlin
import su.funtime.library.configuration.Configuration
import su.funtime.library.configuration.ConfigurationManager
import su.funtime.library.configuration.annotation.ConfigFile
import su.funtime.library.configuration.annotation.misc.Comment
import su.funtime.library.database.DatabaseType
import java.time.Duration

@ConfigFile("config.yml")
class MainConfig : Configuration() {
    @Comment("Настройки плагина")
    val settings = Settings()

    @Comment("Настройки базы данных")
    val database = Database()

    class Settings {
        var debug = false
        var autosave = Duration.ofMinutes(5)
        var maxPlayers = 100
        var worlds = listOf("world", "world_nether")
        var limits = mapOf("vip" to 10)
    }

    class Database {
        var type = DatabaseType.MYSQL
        var host = "localhost"
        var port = 3306
        var database = "minecraft"
        var username = "root"
        var password = ""
    }

    override fun validate() {
        require(settings.maxPlayers > 0) { "Лимит игроков должен быть положительным" }
        require(settings.autosave > Duration.ZERO) { "Интервал сохранения должен быть положительным" }
        require(database.port in 1..65535) { "Порт должен быть в диапазоне 1–65535" }
    }
}
```

У каждого класса настроек должен быть конструктор без аргументов. Задавай значения по умолчанию в полях. Для пропуска служебных полей используй `@Transient`. Метод `validate()` должен только проверять данные, поскольку при записи он может вызываться несколько раз.

```kotlin
val main = plugin.configs.load<MainConfig>()
val config by main
val nether = plugin.configs.load<MainConfig>("worlds/nether.yml")

plugin.log.info("Лимит игроков: {}", config.settings.maxPlayers)
nether.value.settings.maxPlayers = 35
nether.save()

main.reload().onFailure { plugin.log.error("Ошибка загрузки config.yml", it) }
```

Делегат `by main` и `main.value` отдают актуальную версию. Если сохранить `val old = main.value`, переменная продолжит ссылаться на старый объект после reload. Для одного нормализованного пути возвращается один дескриптор. Явный путь заменяет путь аннотации. В этом случае аннотацию можно опустить.

## Загрузка и запись

- При первом вызове `load` создаются папки и файл. Ошибка первой загрузки вызывает `ConfigurationException`.
- При загрузке новых полей библиотека дописывает их значения по умолчанию. Пользовательские списки и карты, включая пустые, не заполняются элементами из примера. Вложенные объекты внутри коллекций получают новые поля.
- Ключи полей записываются в kebab-case. Ключи пользовательских карт сохраняют регистр. Примеры длительности — `5m`, `1h 30m`, `250ms`, `PT5M`.
- `reload()` возвращает `Result<T>`. При ошибке сохраняются предыдущий объект и текущее содержимое файла. `reloadAll()` возвращает отдельный результат для каждого пути. Успешные файлы обновляются независимо.
- `save()` явно записывает текущее состояние. При правке файла вручную сначала вызови `reload()`. Изменения mutable-полей в памяти не откатываются при неудачном сохранении. Запись идёт через временный файл в той же папке с атомарной заменой.
- Paper сохраняет комментарии ключей и секций. При перезаписи форматирование может меняться, а комментарии отдельных элементов списка могут потеряться. Используй простые ключи, явные значения без YAML-ссылок и без `null`. Строки со специальными значениями YAML заключай в кавычки.
- Операции синхронные. Для Location требуется загруженный мир, для ItemStack используется Base64 от Bukkit-сериализации. Работай с этими типами в основном потоке сервера.
- Дополнительные сериализаторы регистрируй через `configs.serializers.register(MyType::class.java, MySerializer())` до первой загрузки. Унаследуй сериализатор от `ConfigurationSerializer<MyType>` и реализуй `read` и `write`.
