package su.funtime.library.text

import me.clip.placeholderapi.PlaceholderAPI
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import me.clip.placeholderapi.replacer.CharsReplacer
import me.clip.placeholderapi.replacer.Replacer
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.Server
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.PluginManager
import org.bukkit.event.server.PluginDisableEvent
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.nio.file.Files
import su.funtime.library.configuration.MainConfig
import su.funtime.library.configuration.ConfigurationManager
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import su.funtime.library.extension.*
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.text.placeholder.PlaceholderParser
import su.funtime.library.text.placeholder.PlaceholderRegistry

class PlaceholderTest {
    @AfterEach fun cleanup() = PlaceholderRegistry.clear()

    @Test fun resolvesOnlyUsedArgumentsAndRespectsPriority() {
        var calls = 0
        PlaceholderRegistry.register("nick") { "Глобальный" }
        PlaceholderRegistry.register("unused") { error("Лишний вызов") }
        PlaceholderRegistry.register("price") { calls++; it.data.getValue("cost") }
        val context = PlaceholderContext(data = mapOf("cost" to 15), placeholders = mapOf("nick" to { "Контекст" }))
        assertEquals("Контекст 15 15", "<nick> <price> <price>".toComponent(context).toPlain())
        assertEquals(1, calls)
        val local = PlaceholderContext(values = mapOf("nick" to "Локальный"), placeholders = context.placeholders)
        assertEquals("Локальный", "<nick>".parsePlaceholders(local))
        assertEquals("Глобальный", "<nick>".toComponent().toPlain())
        assertEquals("5000", "<price>".parsePlaceholders("price" to 5000))
        assertEquals("42", PlaceholderParser.parse("<n>", "n" to { 42 }))
    }

    @Test fun untrustedValuesAreNeverReparsed() {
        PlaceholderRegistry.register("nick") { "Скрытый" }
        val attack = "<click:run_command:'/op x'><red><nick>%player_name%"
        val result = TextFormatter.miniMessage("<green><item>", "item" to attack)
        assertEquals(attack, result.toPlain())
        assertNull(result.clickEvent())
        assertTrue(result.children().all { it.clickEvent() == null })
        assertEquals("<nick>", "<value>".parsePlaceholders("value" to "<nick>"))
        assertEquals("&c<nick>", TextFormatter.legacy("&a<value>", "value" to "&c<nick>").toPlain())
        assertEquals("<unknown> %unknown_tag%", "<unknown> %unknown_tag%".toComponent().toPlain())
        assertThrows(IllegalArgumentException::class.java) { PlaceholderRegistry.register("red") { "X" } }
        assertEquals("A", "<red>A".toComponent("red" to "X").toPlain())
    }

    @Test fun componentFormattingAndJsonRoundTrip() {
        val link = Component.text("Меню", NamedTextColor.GOLD).clickEvent(ClickEvent.runCommand("/menu"))
        val inserted = TextFormatter.miniMessage("<item>", "item" to link)
        assertEquals(link, inserted)
        assertEquals(link, TextFormatter.json(link.toJson()))
        assertEquals("A", TextFormatter.json("""{"text":"<value>"}""", "value" to "A").toPlain())
        assertEquals("<red>A", TextFormatter.plain("<red><item>", "item" to "A").toPlain())
        assertEquals("X", "<item>".toComponent("item" to TextFormatter.trusted("<bold>X")).toPlain())
        assertEquals("Меню", TextFormatter.miniMessage(link.toMiniMessage()).toPlain())
    }

    @Test fun nestedBuilderAndDecorations() {
        val text = TextComponentBuilder.build {
            append("FunTime") { color("#FF5500"); bold(); italic() }
            newLine()
            append("Меню") {
                runCommand("/menu")
                hover("<yellow>Открыть")
                append("!") { underlined() }
            }
        }
        assertEquals("FunTime\nМеню!", text.toPlain())
        assertEquals(ClickEvent.runCommand("/menu"), text.children().last().clickEvent())
        assertNotNull(text.children().last().hoverEvent())
        assertEquals(TextDecoration.State.FALSE, text.withoutItalic().children().first().decoration(TextDecoration.ITALIC))
        assertEquals(TextDecoration.State.FALSE, text.withoutDecorations().children().first().decoration(TextDecoration.BOLD))
    }

    @Test fun registryOwnershipAndRecursion() {
        val plugin = Mockito.mock(Plugin::class.java)
        PlaceholderRegistry.register("owner", plugin) { "A" }
        PlaceholderRegistry.register("loop") { "<loop>".parsePlaceholders() }
        assertEquals("<loop>", "<loop>".parsePlaceholders())
        val event = Mockito.mock(PluginDisableEvent::class.java)
        Mockito.`when`(event.plugin).thenReturn(plugin)
        PlaceholderRegistry.onDisable(event)
        assertEquals(setOf("loop"), PlaceholderRegistry.names)
        assertTrue(PlaceholderRegistry.unregister("loop"))
    }

    @Test fun normalConfigurationStoresMessages(@TempDir dir: Path) {
        val handle = ConfigurationManager(dir).load<MainConfig>()
        val path = dir.resolve("config.yml")
        assertTrue(Files.readString(path).contains("messages:"))
        assertEquals("Ты купил алмаз за 50$", handle.value.messages.purchase.toComponent("item" to "алмаз", "price" to 50).toPlain())
        Files.writeString(path, "messages:\n  welcome: 'Привет, <nick>'")
        assertEquals("Привет, Alex", handle.reload().getOrThrow().messages.welcome.toComponent("nick" to "Alex").toPlain())
    }

    @Test fun optionalPapiHandlesOfflineAndTrustedValues() {
        val server = Mockito.mock(Server::class.java)
        val manager = Mockito.mock(PluginManager::class.java)
        val player = Mockito.mock(OfflinePlayer::class.java)
        Mockito.`when`(server.pluginManager).thenReturn(manager)
        Mockito.`when`(server.isPrimaryThread).thenReturn(true)
        Mockito.mockStatic(Bukkit::class.java).use { bukkit ->
            bukkit.`when`<Server> { Bukkit.getServer() }.thenReturn(server)
            val context = PlaceholderContext(offlinePlayer = player, values = mapOf("item" to "X"))
            assertEquals("%player_name%", "%player_name%".toComponent(context).toPlain())
            Mockito.`when`(manager.isPluginEnabled("PlaceholderAPI")).thenReturn(true)
            val expansion = Mockito.mock(PlaceholderExpansion::class.java)
            Mockito.`when`(expansion.onRequest(player, "name")).thenReturn("<red>Alex", "&aAlex", "<green>Alex")
            val replacer = CharsReplacer(Replacer.Closure.PERCENT)
            Mockito.mockStatic(PlaceholderAPI::class.java).use { api ->
                for (token in listOf("%player_name%", "%missing_id%")) {
                    api.`when`<String> { PlaceholderAPI.setPlaceholders(player, token) }.thenAnswer {
                        replacer.apply(token, player) { id -> if (id == "player") expansion else null }
                    }
                }
                assertEquals("%missing_id%", "%missing_id%".parsePlaceholders(context))
                assertEquals("X <red>Alex", "<item> %player_name%".toComponent(context).toPlain())
                val legacy = PlaceholderContext(offlinePlayer = player, papiFormat = TextFormat.LEGACY)
                assertEquals("Alex", "%player_name%".toComponent(legacy).toPlain())
                val trusted = PlaceholderContext(offlinePlayer = player, papiFormat = TextFormat.MINI_MESSAGE)
                assertEquals(Component.text("Alex", NamedTextColor.GREEN), "%player_name%".toComponent(trusted))
                Mockito.`when`(server.isPrimaryThread).thenReturn(false)
                assertThrows(IllegalStateException::class.java) { "%player_name%".parsePlaceholders(context) }
            }
        }
    }
}
