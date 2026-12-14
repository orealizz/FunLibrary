package su.funtime.library.text

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class TextFormatterTest {
    @Test fun miniMessagePreservesColorAndClickEvent() {
        val component = TextFormatter.format("<green><click:run_command:'/spawn'>Спавн</click></green>")
        assertEquals(Component.text("Спавн", NamedTextColor.GREEN)
            .clickEvent(ClickEvent.runCommand("/spawn")), component)
    }

    @Test fun legacySupportsBothPrefixesAndHexFormats() {
        for (message in listOf("&aПривет", "§aПривет")) {
            assertEquals(Component.text("Привет", NamedTextColor.GREEN), TextFormatter.format(message, TextFormat.LEGACY))
        }
        for (message in listOf("&#123abcПривет", "§#123abcПривет", "&x&1&2&3&a&b&cПривет", "§x§1§2§3§a§b§cПривет")) {
            assertEquals(Component.text("Привет", TextColor.color(0x123abc)), TextFormatter.legacy(message))
        }
    }

    @Test fun legacyResetStopsBoldFormatting() {
        val component = TextFormatter.legacy("&lЖирный&rОбычный")
        assertEquals(Component.text().append(
            Component.text("Жирный").decorate(TextDecoration.BOLD),
            Component.text("Обычный")
        ).build(), component)
    }

    @Test fun explicitFormatsPreserveOtherSyntaxAndLiteralText() {
        assertEquals(Component.text("&aПривет"), TextFormatter.miniMessage("&aПривет"))
        assertEquals(Component.text("<green>Привет</green>"), TextFormatter.legacy("<green>Привет</green>"))
        assertEquals(Component.text("Параграф § hello"), TextFormatter.legacy("Параграф § hello"))
        assertEquals(Component.empty(), TextFormatter.format(""))
        assertEquals(Component.empty(), TextFormatter.legacy(""))
    }
}
