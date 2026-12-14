package su.funtime.library.game.item

import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.extension.edit

class ItemTemplate internal constructor(private val factory: (ExpressionContext) -> ItemStack) {
    constructor(material: Material, block: ItemBuilder.(ExpressionContext) -> Unit = {}) :
        this({ context -> ItemFactory.create(material) { block(context) } })

    fun create(context: ExpressionContext) = factory(context)
    fun create(vararg arguments: Pair<String, Any>) = create(ExpressionContext(variables = mapOf(*arguments)))

    companion object {
        fun from(source: ItemStack, block: ItemBuilder.(ExpressionContext) -> Unit = {}): ItemTemplate {
            val snapshot = source.clone()
            return ItemTemplate { context -> snapshot.clone().edit { block(context) } }
        }
    }
}
