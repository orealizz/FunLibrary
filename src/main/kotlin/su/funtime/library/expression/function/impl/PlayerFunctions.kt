package su.funtime.library.expression.function.impl

import com.ezylang.evalex.config.ExpressionConfiguration
import me.clip.placeholderapi.PlaceholderAPI
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player
import su.funtime.library.expression.ExpressionValue
import su.funtime.library.expression.ExpressionValue.Type
import su.funtime.library.expression.ExpressionValue.Type.NUMBER
import su.funtime.library.expression.ExpressionValue.Type.STRING
import su.funtime.library.expression.function.ExpressionFunction

internal object PlayerFunctions {
    fun register(config: ExpressionConfiguration) {
        fun add(name: String, vararg types: Type, action: Player.(List<ExpressionValue>) -> Any) {
            val function = ExpressionFunction(name, types.size, types.toList()) { context, args ->
                val player = requireNotNull(context.player) { "В контексте отсутствует игрок" }
                check(Bukkit.isPrimaryThread()) { "Игровые функции доступны только в основном потоке сервера" }
                player.action(args)
            }
            config.functionDictionary.addFunction(name, function)
        }

        add("health") { health }
        add("max_health") { checkNotNull(getAttribute(Attribute.MAX_HEALTH)) { "Нет атрибута максимального здоровья" }.value }
        add("level") { level }
        add("food") { foodLevel }
        add("online") { isOnline }
        add("permission", STRING) { hasPermission(it.single().asString()) }
        add("has_item", STRING, NUMBER) { args ->
            val name = args[0].asString()
            val material = requireNotNull(Material.matchMaterial(name)) { "Неизвестный материал «$name»" }
            val amount = args[1].asInt()
            require(amount > 0) { "Количество предметов должно быть положительным" }
            inventory.contains(material, amount)
        }
        add("placeholder", STRING) { args ->
            check(Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) { "PlaceholderAPI не подключён" }
            val id = args.single().asString().trim().removeSurrounding("%")
            require(id.isNotBlank() && '%' !in id) { "Некорректный идентификатор плейсхолдера" }
            val input = "%$id%"
            PlaceholderAPI.setPlaceholders(this, input).also {
                check(it != input) { "Неизвестный плейсхолдер «$id»" }
            }
        }
    }
}
