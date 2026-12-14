package su.funtime.library.pdc.type.impl

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.time.Duration
import java.time.format.DateTimeParseException

object DurationType : PersistentDataType<String, Duration> {
    override fun getPrimitiveType() = String::class.java
    override fun getComplexType() = Duration::class.java

    override fun toPrimitive(complex: Duration, context: PersistentDataAdapterContext): String {
        require(!complex.isNegative) { "Длительность не может быть отрицательной" }
        return complex.toString()
    }

    override fun fromPrimitive(primitive: String, context: PersistentDataAdapterContext): Duration {
        val duration = try {
            Duration.parse(primitive)
        } catch (error: DateTimeParseException) {
            throw IllegalArgumentException("Некорректная длительность ISO-8601", error)
        }
        require(!duration.isNegative) { "Длительность не может быть отрицательной" }
        return duration
    }
}
