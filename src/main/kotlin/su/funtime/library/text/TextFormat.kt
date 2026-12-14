package su.funtime.library.text

import su.funtime.library.text.format.ComponentFormatter
import su.funtime.library.text.format.impl.JsonTextFormatter
import su.funtime.library.text.format.impl.LegacyFormatter
import su.funtime.library.text.format.impl.MiniMessageFormatter
import su.funtime.library.text.format.impl.PlainTextFormatter

enum class TextFormat(internal val formatter: ComponentFormatter) {
    MINI_MESSAGE(MiniMessageFormatter),
    LEGACY(LegacyFormatter),
    PLAIN(PlainTextFormatter),
    JSON(JsonTextFormatter)
}
