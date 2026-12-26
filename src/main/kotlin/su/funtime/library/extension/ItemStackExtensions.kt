package su.funtime.library.extension

import org.bukkit.inventory.ItemStack
import su.funtime.library.game.item.ItemBuilder
import su.funtime.library.game.item.ItemMatcher
import su.funtime.library.pdc.PdcKey
import su.funtime.library.pdc.pdcKey
import java.util.UUID

object ItemKeys {
    val FTID = pdcKey<String>("minecraft", "ftid")
    val DONITEM = pdcKey<Boolean>("minecraft", "don-item")
}

private val instanceKey = pdcKey<UUID>("funitems", "uuid")

var ItemStack.typeId: String?
    get() = pdc[ItemKeys.FTID]
    set(value) {
        if (value == null) pdc.remove(ItemKeys.FTID) else pdc[ItemKeys.FTID] = value
    }

val ItemStack.instanceIdOrNull get() = pdc[instanceKey]
val ItemStack.isNotEmpty get() = !isEmpty
fun ItemStack.matches(matcher: ItemMatcher) = matcher.matches(this)

fun ItemStack.edit(block: ItemBuilder.() -> Unit): ItemStack {
    require(!isEmpty) { "Нельзя редактировать пустой предмет" }
    return ItemBuilder(this).apply(block).build()
}

fun ItemStack.copy(amount: Int = this.amount, block: ItemBuilder.() -> Unit = {}): ItemStack {
    require(amount in 1..99) { "Количество должно быть от 1 до 99" }
    return asQuantity(amount).edit(block)
}

fun ItemStack.instanceId(key: PdcKey<UUID> = instanceKey): UUID =
    pdc.getOrPut(key) { UUID.randomUUID() }
