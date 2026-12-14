package su.funtime.library.configuration.serializer.type

import org.spongepowered.configurate.ConfigurationNode
import su.funtime.library.configuration.serializer.ConfigurationSerializer
import java.time.Duration

class DurationSerializer : ConfigurationSerializer<Duration>() {
    private val part = Regex("""(\d+)(ms|d|h|m|s)""")

    override fun read(node: ConfigurationNode): Duration {
        val text = requireNotNull(node.string).trim().lowercase()
        if (text.startsWith("p") || text.startsWith("-p")) return Duration.parse(text)
        var result = Duration.ZERO
        var position = 0
        for (match in part.findAll(text)) {
            require(text.substring(position, match.range.first).isBlank()) { "Некорректная длительность: $text" }
            val amount = match.groupValues[1].toLong()
            result = result.plus(when (match.groupValues[2]) {
                "d" -> Duration.ofDays(amount)
                "h" -> Duration.ofHours(amount)
                "m" -> Duration.ofMinutes(amount)
                "s" -> Duration.ofSeconds(amount)
                else -> Duration.ofMillis(amount)
            })
            position = match.range.last + 1
        }
        require(position > 0 && position == text.length) { "Ожидается длительность, например 5m или 1h 30m" }
        return result
    }

    override fun write(node: ConfigurationNode, value: Duration) {
        node.raw(when {
            value.isNegative || value.nano != 0 -> value.toString()
            value.isZero -> "0s"
            value.seconds % 86400 == 0L -> "${value.toDays()}d"
            value.seconds % 3600 == 0L -> "${value.toHours()}h"
            value.seconds % 60 == 0L -> "${value.toMinutes()}m"
            else -> "${value.seconds}s"
        })
    }
}
