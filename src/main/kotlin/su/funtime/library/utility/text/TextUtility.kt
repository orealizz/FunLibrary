package su.funtime.library.utility.text

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer

object TextUtility {
    private val miniMessageParser = MiniMessage.miniMessage()
    private val legacySerializer = LegacyComponentSerializer.builder()
        .character('&')
        .hexColors()
        .build()
    private val sectionCodes = Regex("§(?=[0-9a-fk-orx])|§(?=#[0-9a-f]{6})", RegexOption.IGNORE_CASE)

    @JvmStatic
    @JvmOverloads
    fun format(message: String, format: TextFormat = TextFormat.MINI_MESSAGE): Component = when (format) {
        TextFormat.MINI_MESSAGE -> miniMessage(message)
        TextFormat.LEGACY -> legacy(message)
    }

    @JvmStatic
    fun miniMessage(message: String): Component = miniMessageParser.deserialize(message)

    @JvmStatic
    fun legacy(message: String): Component = legacySerializer.deserialize(sectionCodes.replace(message, "&"))
}
