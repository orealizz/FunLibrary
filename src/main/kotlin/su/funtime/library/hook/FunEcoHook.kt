package su.funtime.library.hook

import java.util.UUID
import su.funtime.eco.api.FunEcoAPI
import su.funtime.eco.economy.EconomyOperation
import su.funtime.eco.economy.EconomySource

class FunEcoHook(val api: FunEcoAPI) {
    fun balance(owner: UUID, currency: String) = api.balance(owner, currency)
    fun balances(owner: UUID) = api.balances(owner)
    fun has(owner: UUID, currency: String, amount: Long) = api.has(owner, currency, amount)
    fun execute(operation: EconomyOperation) = api.execute(operation)
    @JvmOverloads fun deposit(owner: UUID, currency: String, amount: Long, source: EconomySource, comment: String = "") =
        api.deposit(owner, currency, amount, source, comment)
    @JvmOverloads fun withdraw(owner: UUID, currency: String, amount: Long, comment: String = "") =
        api.withdraw(owner, currency, amount, comment)
    @JvmOverloads fun transfer(owner: UUID, recipient: UUID, currency: String, amount: Long, comment: String = "") =
        api.transfer(owner, recipient, currency, amount, comment)
}
