package su.funtime.library.pdc

import io.papermc.paper.persistence.PersistentDataContainerView
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataContainer

class PdcContainer internal constructor(
    private val view: () -> PersistentDataContainerView,
    private val write: ((PersistentDataContainer) -> Unit) -> Unit
) {
    constructor(container: PersistentDataContainer) : this({ container }, { it(container) })

    val keys: Set<NamespacedKey> get() = view().keys.toSet()
    val isEmpty: Boolean get() = view().isEmpty

    operator fun <T : Any> set(key: PdcKey<T>, value: T) {
        write { it.set(key.key, key.type, value) }
    }

    operator fun <T : Any> get(key: PdcKey<T>): T? {
        val data = view()
        if (!data.has(key.key)) return null
        require(data.has(key.key, key.type)) { "Несовместимый тип PDC для ${key.key}" }
        return try {
            requireNotNull(data.get(key.key, key.type)) { "Данные отсутствуют" }
        } catch (error: RuntimeException) {
            throw IllegalArgumentException("Повреждены данные PDC ${key.key}: ${error.message}", error)
        }
    }

    fun <T : Any> getOrDefault(key: PdcKey<T>, default: T) = get(key) ?: default
    fun <T : Any> getOrPut(key: PdcKey<T>, default: () -> T): T =
        get(key) ?: default().also { set(key, it) }

    fun has(key: PdcKey<*>) = view().has(key.key, key.type)
    operator fun contains(key: PdcKey<*>) = has(key)
    fun remove(key: PdcKey<*>) = write { it.remove(key.key) }
    fun <T : Any> consume(key: PdcKey<T>): T? = get(key)?.also { remove(key) }

    fun clear(namespace: String) {
        require(namespace.isNotBlank()) { "Не указано пространство имён" }
        write { data -> data.keys.filter { it.namespace == namespace }.forEach(data::remove) }
    }

    fun clearAll() = write { data -> data.keys.toList().forEach(data::remove) }

    fun copyTo(target: PdcContainer, replace: Boolean = false) {
        val source = view()
        target.write { source.copyTo(it, replace) }
    }

    fun nested(key: PdcKey<PersistentDataContainer>, block: PdcContainer.() -> Unit) {
        val child = get(key) ?: view().adapterContext.newPersistentDataContainer()
        PdcContainer(child).edit(block)
        set(key, child)
    }

    fun edit(block: PdcContainer.() -> Unit) {
        write { container ->
            var current: PersistentDataContainer? = container
            fun active() = checkNotNull(current) { "Редактирование PDC уже завершено" }
            try {
                PdcContainer({ active() }, { change -> change(active()) }).block()
            } finally {
                current = null
            }
        }
    }
}
