package su.funtime.library.hook

import org.bukkit.entity.Player
import su.funtime.loots.api.FunLootsAPI

class FunLootsHook {
    fun isReady() = FunLootsAPI.isReady()
    fun ids() = FunLootsAPI.ids()
    fun generate(id: String) = FunLootsAPI.generate(id)
    fun give(player: Player, id: String) = FunLootsAPI.give(player, id)
}
