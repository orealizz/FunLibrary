package su.funtime.library.text.format.impl

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer
import su.funtime.library.text.format.ComponentFormatter

object JsonTextFormatter : ComponentFormatter {
    private val serializer = GsonComponentSerializer.gson()

    override fun deserialize(text: String): Component = try {
        serializer.deserialize(text)
    } catch (error: RuntimeException) {
        throw IllegalArgumentException("Некорректный JSON компонента Adventure", error)
    }

    override fun serialize(component: Component) = serializer.serialize(component)
}
