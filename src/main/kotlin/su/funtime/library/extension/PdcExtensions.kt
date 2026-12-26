package su.funtime.library.extension

import org.bukkit.block.TileState
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataHolder
import su.funtime.library.pdc.PdcContainer

val ItemStack.pdc: PdcContainer
    get() = PdcContainer({ persistentDataContainer }) { change ->
        check(!isEmpty && editPersistentDataContainer { change(it) }) { "Не удалось изменить PDC предмета" }
    }

val PersistentDataContainer.pdc get() = PdcContainer(this)

val PersistentDataHolder.pdc: PdcContainer
    get() = PdcContainer({ persistentDataContainer }) { change ->
        change(persistentDataContainer)
        if (this is TileState && isPlaced) {
            check(update(false, false)) { "Блок изменился, применить PDC не удалось" }
        }
    }

fun ItemStack.editPdc(block: PdcContainer.() -> Unit) = pdc.edit(block)
fun PersistentDataHolder.editPdc(block: PdcContainer.() -> Unit) = pdc.edit(block)
fun PersistentDataContainer.editPdc(block: PdcContainer.() -> Unit) = pdc.edit(block)
