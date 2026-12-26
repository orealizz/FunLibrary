package su.funtime.library.text

import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.Style
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import su.funtime.library.text.placeholder.PlaceholderContext

@DslMarker
annotation class ComponentDsl

@ComponentDsl
class TextComponentBuilder private constructor(private var component: Component, private val context: PlaceholderContext) {
    companion object {
        fun build(context: PlaceholderContext = PlaceholderContext.empty, block: TextComponentBuilder.() -> Unit): Component =
            TextComponentBuilder(Component.empty(), context).apply(block).component
    }

    fun append(value: Component, block: TextComponentBuilder.() -> Unit = {}) {
        component = component.append(TextComponentBuilder(value, context).apply(block).component)
    }

    fun append(value: String, block: TextComponentBuilder.() -> Unit = {}) = append(Component.text(value), block)
    fun miniMessage(value: String, block: TextComponentBuilder.() -> Unit = {}) =
        append(TextFormatter.miniMessage(value, context), block)
    fun legacy(value: String, block: TextComponentBuilder.() -> Unit = {}) =
        append(TextFormatter.legacy(value, context), block)
    fun translatable(key: String, vararg args: Component, block: TextComponentBuilder.() -> Unit = {}) =
        append(Component.translatable(key, *args), block)
    fun newLine() = append(Component.newline())
    fun style(style: Style) { component = component.style(style) }
    fun color(color: TextColor) { component = component.color(color) }
    fun color(hex: String) = color(requireNotNull(TextColor.fromHexString(hex)) { "Некорректный HEX-цвет «$hex»" })
    fun decoration(type: TextDecoration, enabled: Boolean = true) { component = component.decoration(type, enabled) }
    fun bold(enabled: Boolean = true) = decoration(TextDecoration.BOLD, enabled)
    fun italic(enabled: Boolean = true) = decoration(TextDecoration.ITALIC, enabled)
    fun underlined(enabled: Boolean = true) = decoration(TextDecoration.UNDERLINED, enabled)
    fun strikethrough(enabled: Boolean = true) = decoration(TextDecoration.STRIKETHROUGH, enabled)
    fun obfuscated(enabled: Boolean = true) = decoration(TextDecoration.OBFUSCATED, enabled)
    fun click(event: ClickEvent<*>?) { component = component.clickEvent(event) }
    fun hover(event: HoverEvent<*>?) { component = component.hoverEvent(event) }
    fun hover(value: Component) = hover(HoverEvent.showText(value))
    fun hover(text: String) = hover(TextFormatter.miniMessage(text, context))
    fun runCommand(command: String) = click(ClickEvent.runCommand(command))
    fun suggestCommand(command: String) = click(ClickEvent.suggestCommand(command))
    fun openUrl(url: String) = click(ClickEvent.openUrl(url))
    fun copyToClipboard(text: String) = click(ClickEvent.copyToClipboard(text))
    fun font(key: Key) { component = component.font(key) }
    fun insertion(text: String?) { component = component.insertion(text) }
}
