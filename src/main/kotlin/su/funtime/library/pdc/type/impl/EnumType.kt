package su.funtime.library.pdc.type.impl

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType

class EnumType<T : Any>(private val type: Class<T>) : PersistentDataType<String, T> {
    private val values = requireNotNull(type.enumConstants) { "Ожидается перечисление" }
        .associateBy { (it as Enum<*>).name }

    override fun getPrimitiveType() = String::class.java
    override fun getComplexType() = type
    override fun toPrimitive(complex: T, context: PersistentDataAdapterContext) = (complex as Enum<*>).name
    override fun fromPrimitive(primitive: String, context: PersistentDataAdapterContext) =
        requireNotNull(values[primitive]) { "Неизвестный элемент ${type.simpleName}: $primitive" }
}
