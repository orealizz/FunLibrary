package su.funtime.library.text.format

import net.kyori.adventure.text.Component

interface ComponentFormatter {
    fun deserialize(text: String): Component
    fun serialize(component: Component): String
}
