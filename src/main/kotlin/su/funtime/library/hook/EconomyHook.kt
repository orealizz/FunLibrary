package su.funtime.library.hook

import org.bukkit.OfflinePlayer

interface EconomyHook {
    val providerName: String
    val currencyName: String
    val currencyNamePlural: String
    val fractionalDigits: Int
    fun format(amount: Double): String
    fun hasAccount(player: OfflinePlayer): Boolean
    fun createAccount(player: OfflinePlayer): Boolean
    fun ensureAccount(player: OfflinePlayer) = hasAccount(player) || createAccount(player)
    fun formattedBalance(player: OfflinePlayer) = format(balance(player))

    fun setBalance(player: OfflinePlayer, amount: Double): Boolean {
        require(amount.isFinite() && amount >= 0) { "Баланс должен быть конечным и неотрицательным" }
        val difference = amount - balance(player)
        return when {
            difference > 0 -> deposit(player, difference)
            difference < 0 -> withdraw(player, -difference)
            else -> difference == 0.0
        }
    }

    fun clear(player: OfflinePlayer) = setBalance(player, 0.0)

    fun balance(player: OfflinePlayer): Double
    fun has(player: OfflinePlayer, amount: Double): Boolean
    fun deposit(player: OfflinePlayer, amount: Double): Boolean
    fun withdraw(player: OfflinePlayer, amount: Double): Boolean
}
