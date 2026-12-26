package su.funtime.library.hook.impl

import net.milkbowl.vault.economy.Economy
import org.bukkit.OfflinePlayer
import su.funtime.library.hook.EconomyHook

class VaultHook(private val economy: Economy) : EconomyHook {
    override val providerName get() = economy.name
    override val currencyName get() = economy.currencyNameSingular()
    override val currencyNamePlural get() = economy.currencyNamePlural()
    override val fractionalDigits get() = economy.fractionalDigits()
    override fun format(amount: Double): String {
        require(amount.isFinite()) { "Сумма должна быть конечной" }
        return economy.format(amount)
    }

    override fun hasAccount(player: OfflinePlayer) = economy.hasAccount(player)
    override fun createAccount(player: OfflinePlayer) = economy.createPlayerAccount(player)
    override fun balance(player: OfflinePlayer) = economy.getBalance(player)
    override fun has(player: OfflinePlayer, amount: Double) = economy.has(player, checked(amount))
    override fun deposit(player: OfflinePlayer, amount: Double) =
        economy.depositPlayer(player, checked(amount)).transactionSuccess()

    override fun withdraw(player: OfflinePlayer, amount: Double) =
        economy.withdrawPlayer(player, checked(amount)).transactionSuccess()

    private fun checked(amount: Double): Double {
        require(amount.isFinite() && amount >= 0) { "Сумма должна быть конечной и неотрицательной" }
        return amount
    }
}
