package su.funtime.library.game.item

import io.papermc.paper.datacomponent.DataComponentType
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import su.funtime.library.pdc.PdcKey
import su.funtime.library.extension.pdc
import su.funtime.library.text.TextFormatter
import java.util.Objects

class ItemMatcher internal constructor(private val condition: (ItemStack) -> Boolean) {
    fun matches(item: ItemStack?) = item != null && !item.isEmpty && condition(item)
    infix fun and(other: ItemMatcher) = ItemMatcher { condition(it) && other.condition(it) }
    infix fun or(other: ItemMatcher) = ItemMatcher { condition(it) || other.condition(it) }
    operator fun not() = ItemMatcher { !condition(it) }

    fun find(inventory: Inventory) = inventory.contents.firstOrNull(::matches)
    fun findAll(inventory: Inventory) = inventory.contents.filterNotNull().filter(::matches)
    fun slots(inventory: Inventory): List<Int> {
        val contents = inventory.contents
        return contents.indices.filter { matches(contents[it]) }
    }

    class Builder {
        private val tests = mutableListOf<(ItemStack) -> Boolean>()
        fun where(test: (ItemStack) -> Boolean) { tests += test }
        fun material(value: Material) = where { it.type == value }
        fun amount(value: Int) = where { it.amount == value }
        fun amount(range: IntRange) = where { it.amount in range }
        fun name(value: Component) = data(DataComponentTypes.CUSTOM_NAME, value)
        fun name(value: String) = name(TextFormatter.miniMessage(value))
        fun lore(lines: List<Component>) = where { it.lore().orEmpty() == lines }
        fun lore(vararg lines: String) = lore(lines.map(TextFormatter::miniMessage))
        fun pdc(key: PdcKey<*>) = where { it.pdc.has(key) }
        fun <T : Any> pdc(key: PdcKey<T>, expected: T) = where { item ->
            val data = item.pdc
            data.has(key) && Objects.deepEquals(data[key], expected)
        }
        fun enchantment(type: Enchantment, minLevel: Int = 1) {
            require(minLevel > 0) { "Уровень должен быть положительным" }
            where { it.getEnchantmentLevel(type) >= minLevel }
        }

        fun damage(range: IntRange) = where { (it.getData(DataComponentTypes.DAMAGE) ?: 0) in range }
        fun durability(range: IntRange) = where {
            val max = it.getData(DataComponentTypes.MAX_DAMAGE)
            max != null && max - (it.getData(DataComponentTypes.DAMAGE) ?: 0) in range
        }
        fun itemModel(key: NamespacedKey) = data(DataComponentTypes.ITEM_MODEL, key)
        fun customModelData(value: Int) = where {
            it.getData(DataComponentTypes.CUSTOM_MODEL_DATA)?.floats()?.firstOrNull() == value.toFloat()
        }
        fun data(type: DataComponentType) = where { it.hasData(type) }
        fun <T : Any> data(type: DataComponentType.Valued<T>, value: T) = where { it.getData(type) == value }

        internal fun build(): ItemMatcher {
            val conditions = tests.toList()
            return ItemMatcher { item -> conditions.all { it(item) } }
        }
    }
}

fun itemMatcher(block: ItemMatcher.Builder.() -> Unit) = ItemMatcher.Builder().apply(block).build()
