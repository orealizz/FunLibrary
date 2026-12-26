package su.funtime.library.validation.rule.impl

import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import su.funtime.library.validation.Validator

private val nickname = Regex("[A-Za-z0-9_]{3,16}")

fun Validator<String>.playerName(message: String = "Некорректный ник игрока") =
    matches(nickname, message)

fun Validator<String>.material(itemsOnly: Boolean = false, message: String = "Недопустимый материал") =
    check(message, "material") { name ->
        val type = Material.matchMaterial(name)
        type != null && (!itemsOnly || type.isItem && !type.isAir)
    }

fun Validator<ItemStack>.validStack(message: String = "Недопустимый предмет или количество") =
    check(message, "stack") { !it.type.isAir && it.amount in 1..it.maxStackSize }

fun Validator<String>.worldLoaded(message: String = "Мир не загружен") =
    check(message, "world") {
        kotlin.check(Bukkit.isPrimaryThread()) { "Проверка мира доступна только в основном потоке" }
        Bukkit.getWorld(it) != null
    }

fun Validator<String>.onlinePlayer(message: String = "Игрок не в сети") =
    check(message, "online") {
        kotlin.check(Bukkit.isPrimaryThread()) { "Проверка игрока доступна только в основном потоке" }
        Bukkit.getPlayerExact(it) != null
    }
