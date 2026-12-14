package su.funtime.library.text.format.impl

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import su.funtime.library.text.format.ComponentFormatter

object PlainTextFormatter : ComponentFormatter {
    private val serializer = PlainTextComponentSerializer.plainText()
    override fun deserialize(text: String) = serializer.deserialize(text)
    override fun serialize(component: Component) = serializer.serialize(component)
}
