package su.funtime.library.configuration

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import su.funtime.library.configuration.annotation.ConfigFile
import su.funtime.library.configuration.annotation.misc.Comment
import su.funtime.library.configuration.exception.ConfigurationException
import su.funtime.library.database.DatabaseType
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration

class ConfigurationTest {
    @TempDir lateinit var directory: Path
    private val configs by lazy { ConfigurationManager(directory) }
    private val file get() = directory.resolve("config.yml")

    @ConfigFile("config.yml")
    class MainConfig : Configuration() {
        @Comment("Настройки плагина")
        val settings = Settings()
        @Comment("Настройки базы данных")
        val database = Database()
        var groups = listOf(Settings())
        var servers = mapOf("default" to Settings())
        var tags = listOf("test")
        var limits = mapOf("A" to 12)

        class Settings {
            var debug = false
            var autosave = Duration.ofMinutes(5)
            @Comment("Лимит игроков")
            var maxPlayers = 100
        }

        class Database {
            var type = DatabaseType.MYSQL
            var host = "localhost"
            var port = 3306
            var password = ""
        }

        override fun validate() {
            require(settings.maxPlayers > 0) { "Лимит игроков должен быть положительным" }
            require(database.port in 1..65535) { "Некорректный порт" }
        }
    }

    @Test fun defaultsAndComments() {
        val handle = configs.load<MainConfig>()
        val yaml = Files.readString(file)
        assertTrue(yaml.contains("# Настройки плагина"), yaml)
        assertTrue(yaml.contains("max-players: 100"), yaml)
        assertTrue(yaml.contains("autosave: 5m"), yaml)
        assertEquals(Duration.ofMinutes(5), handle.reload().getOrThrow().settings.autosave)
        assertEquals(yaml, Files.readString(file))
    }

    @Test fun upgradesNestedFieldsWithoutLosingUserData() {
        Files.writeString(file, """
            # Моя шапка
            settings:
              # Мой комментарий
              debug: true # диагностика
              autosave: 1h 30m
            database:
              type: SQLITE
              password: '00123'
            groups:
              - debug: true
                custom-key: keep
            servers:
              MyServer:
                max-players: 17
            tags: []
            limits: {VIP: 19}
            custom: 'выбор' # оставить
        """.trimIndent())
        val handle = configs.load<MainConfig>()
        val config by handle
        assertTrue(config.settings.debug)
        assertEquals(90, config.settings.autosave.toMinutes())
        assertEquals(DatabaseType.SQLITE, config.database.type)
        assertEquals("00123", config.database.password)
        assertTrue(config.groups.single().debug)
        assertEquals(17, config.servers.getValue("MyServer").maxPlayers)
        assertEquals(mapOf("VIP" to 19), config.limits)
        assertTrue(config.tags.isEmpty())
        val yaml = Files.readString(file)
        assertTrue(yaml.substringAfter("groups:").substringBefore("servers:").contains("max-players: 100"), yaml)
        for (part in listOf("custom-key: keep", "# Моя шапка", "# Мой комментарий", "# диагностика", "# оставить", "# Лимит игроков", "max-players: 100", "custom:")) {
            assertTrue(yaml.contains(part), yaml)
        }
        assertSame(handle.reload().getOrThrow(), handle.value)
        assertEquals(yaml, Files.readString(file))
    }

    @Test fun invalidReloadKeepsLastSnapshotAndFile() {
        val handle = configs.load<MainConfig>()
        val first = handle.value
        for (invalid in listOf("settings: [", "settings: broken", "tags: foo", "settings: {debug: broken}", "settings: {max-players: -1}",
            "settings: {max-players: oops}", "settings: {autosave: 1xx}", "database: {type: NONE}",
            "settings: {}\nsettings: {}", "database: {port: 99999}")) {
            Files.writeString(file, invalid)
            assertTrue(handle.reload().isFailure, invalid)
            assertSame(first, handle.value)
            assertEquals(invalid, Files.readString(file))
        }
        Files.writeString(file, "settings: {max-players: 45}")
        assertSame(handle.reload().getOrThrow(), handle.value)
        assertEquals(45, handle.value.settings.maxPlayers)
    }

    @Test fun independentFilesAndSave() {
        val a = configs.load<MainConfig>()
        val b = configs.load<MainConfig>("worlds/nether.yml")
        val live by b
        assertSame(b, configs.load<MainConfig>("worlds/./nether.yml"))
        live.settings.maxPlayers = 37
        b.save()
        assertEquals(37, b.reload().getOrThrow().settings.maxPlayers)
        assertEquals(100, a.value.settings.maxPlayers)
        Files.writeString(file, "[")
        Files.writeString(b.path, "settings:\n  max-players: 20")
        val results = configs.reloadAll()
        assertTrue(results.getValue(file).isFailure)
        assertTrue(results.getValue(b.path).isSuccess)
        assertEquals(20, live.settings.maxPlayers)
        assertThrows(IllegalArgumentException::class.java) { configs.load<MainConfig>("../bad.yml") }
    }

    @Test fun saveRemovesDeletedMapKeysAndKeepsUnknownFields() {
        Files.writeString(file, "custom: keep\nlimits: {old: 1}\nsettings:\n  max-players: 45 # сохранить")
        val handle = configs.load<MainConfig>()
        handle.value.limits = mapOf("new" to 3)
        handle.value.settings.maxPlayers = 55
        handle.value.groups = emptyList()
        handle.save()
        val saved = handle.reload().getOrThrow()
        assertEquals(mapOf("new" to 3), saved.limits)
        assertTrue(saved.groups.isEmpty())
        assertEquals(55, saved.settings.maxPlayers)
        assertTrue(Files.readString(file).contains("# сохранить"))
        assertTrue(Files.readString(file).contains("custom: keep"))
    }

    @Test fun failedFirstLoadCanBeRetried() {
        Files.writeString(file, "settings: [")
        assertThrows(ConfigurationException::class.java) { configs.load<MainConfig>() }
        Files.writeString(file, "# Только комментарий\n")
        configs.load<MainConfig>()
        assertTrue(Files.readString(file).startsWith("# Только комментарий"))
    }
}
