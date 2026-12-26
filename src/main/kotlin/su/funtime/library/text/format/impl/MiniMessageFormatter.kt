package su.funtime.library.text.format.impl

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import su.funtime.library.text.format.ComponentFormatter

object MiniMessageFormatter : ComponentFormatter {
    private val serializer = MiniMessage.miniMessage()

    override fun deserialize(text: String) = serializer.deserialize(text)
    fun deserialize(text: String, resolver: TagResolver) = serializer.deserialize(text, resolver)
    override fun serialize(component: Component) = serializer.serialize(component)
    internal fun reserved(name: String) = serializer.tags().has(name)
}
