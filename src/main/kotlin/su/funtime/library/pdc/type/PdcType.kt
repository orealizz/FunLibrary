package su.funtime.library.pdc.type

import com.google.gson.reflect.TypeToken
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import su.funtime.library.pdc.type.impl.DurationType
import su.funtime.library.pdc.type.impl.EnumType
import su.funtime.library.pdc.type.impl.JsonType
import su.funtime.library.pdc.type.impl.UUIDType
import java.util.concurrent.ConcurrentHashMap

object PdcType {
    private val types = ConcurrentHashMap<Class<*>, PersistentDataType<*, *>>()

    init {
        listOf(
            PersistentDataType.BYTE, PersistentDataType.SHORT, PersistentDataType.INTEGER,
            PersistentDataType.LONG, PersistentDataType.FLOAT, PersistentDataType.DOUBLE,
            PersistentDataType.BOOLEAN, PersistentDataType.STRING, PersistentDataType.BYTE_ARRAY,
            PersistentDataType.INTEGER_ARRAY, PersistentDataType.LONG_ARRAY,
            PersistentDataType.TAG_CONTAINER, UUIDType, DurationType
        ).forEach { types[it.complexType] = it }
    }

    fun <T : Any> register(type: PersistentDataType<*, T>) {
        require(types.putIfAbsent(type.complexType, type) == null) {
            "Тип PDC ${type.complexType.name} уже зарегистрирован"
        }
    }

    inline fun <reified T : Any> of() = of(T::class.javaObjectType)

    fun <T : Any> of(type: Class<T>): PersistentDataType<*, T> {
        val adapter = types[type] ?: if (type.isEnum) EnumType(type)
            else error("Не зарегистрирован тип PDC ${type.name}")
        @Suppress("UNCHECKED_CAST")
        return adapter as PersistentDataType<*, T>
    }

    inline fun <reified T : Any> json(noinline validate: (T) -> Unit = {}) =
        JsonType(T::class.javaObjectType, object : TypeToken<T>() {}, validate = validate)

    inline fun <reified T : Any> list() = list(of<T>())
    fun <T : Any> list(type: PersistentDataType<*, T>): PersistentDataType<*, List<T>> =
        PersistentDataType.LIST.listTypeFrom(type)

    val container: PersistentDataType<PersistentDataContainer, PersistentDataContainer> =
        PersistentDataType.TAG_CONTAINER
}
