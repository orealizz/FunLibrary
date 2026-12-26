package su.funtime.library.text.format.impl

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import su.funtime.library.text.format.ComponentFormatter

object LegacyFormatter : ComponentFormatter {
    private val serializer = LegacyComponentSerializer.builder().character('&').hexColors().build()
    private val codes = Regex("§(?=[0-9a-fk-orx])|§(?=#[0-9a-f]{6})", RegexOption.IGNORE_CASE)

    override fun deserialize(text: String) = serializer.deserialize(codes.replace(text, "&"))
    override fun serialize(component: Component) = serializer.serialize(component)
}
