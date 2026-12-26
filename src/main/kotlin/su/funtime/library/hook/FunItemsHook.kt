package su.funtime.library.hook

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import su.funtime.items.api.FunItemsAPI
import su.funtime.items.item.properties.ItemFeature

class FunItemsHook {
    fun isReady(): Boolean { check(Bukkit.isPrimaryThread()); return FunItemsAPI.isReady() }
    fun id(stack: ItemStack?) = FunItemsAPI.getId(stack)
    @JvmOverloads fun item(id: String, feature: ItemFeature? = null) = FunItemsAPI.getFTItem(id, feature)
    fun count(player: Player, id: String) = FunItemsAPI.countFTItem(id, player)
    @JvmOverloads fun give(player: Player, id: String, amount: Int? = null, feature: ItemFeature? = null) =
        FunItemsAPI.giveFTItem(id, player, amount, feature)
}
