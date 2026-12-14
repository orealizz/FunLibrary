package su.funtime.library.pdc.type.impl

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.Strictness
import com.google.gson.reflect.TypeToken
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType

class JsonType<T : Any>(
    private val target: Class<T>,
    private val token: TypeToken<T>,
    private val gson: Gson = defaultGson,
    private val validate: (T) -> Unit = {}
) : PersistentDataType<String, T> {
    private companion object {
        val defaultGson = GsonBuilder().setStrictness(Strictness.STRICT).create()
    }

    override fun getPrimitiveType() = String::class.java
    override fun getComplexType() = target

    override fun toPrimitive(complex: T, context: PersistentDataAdapterContext): String {
        validate(complex)
        return gson.toJson(complex, token.type)
    }

    override fun fromPrimitive(primitive: String, context: PersistentDataAdapterContext): T = try {
        requireNotNull(gson.fromJson(primitive, token)) { "Вместо объекта получен null" }.also(validate)
    } catch (error: Exception) {
        throw IllegalArgumentException("Некорректный JSON для ${target.simpleName}", error)
    }
}
