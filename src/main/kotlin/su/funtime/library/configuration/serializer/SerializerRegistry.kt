package su.funtime.library.configuration.serializer

import org.bukkit.Location
import org.bukkit.inventory.ItemStack
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.ConfigurationOptions
import org.spongepowered.configurate.objectmapping.ObjectMapper
import org.spongepowered.configurate.serialize.SerializationException
import org.spongepowered.configurate.serialize.TypeSerializer
import su.funtime.library.configuration.serializer.type.DurationSerializer
import su.funtime.library.configuration.serializer.type.LocationSerializer
import su.funtime.library.configuration.serializer.type.StackSerializer
import java.lang.reflect.Modifier
import java.lang.reflect.Type
import java.time.Duration
import java.util.function.Predicate

class SerializerRegistry {
    private val custom = linkedMapOf<Class<*>, TypeSerializer<*>>()

    init {
        register(Duration::class.java, DurationSerializer())
        register(Location::class.java, LocationSerializer())
        register(ItemStack::class.java, StackSerializer())
    }

    fun <T : Any> register(type: Class<T>, serializer: TypeSerializer<T>) {
        custom[type] = serializer
    }

    internal fun options(mapper: ObjectMapper.Factory): ConfigurationOptions =
        ConfigurationOptions.defaults()
            .nativeTypes(setOf(String::class.java, Boolean::class.javaObjectType, Number::class.java, Map::class.java, List::class.java))
            .shouldCopyDefaults(true)
            .serializers { builder ->
                custom.forEach { (type, serializer) ->
                    @Suppress("UNCHECKED_CAST")
                    builder.register(type as Class<Any>, serializer as TypeSerializer<Any>)
                }
                val objects = mapper.asTypeSerializer()
                builder.register(Predicate<Type> { type ->
                    type is Class<*> && !type.isEnum && !type.isArray && !type.isPrimitive &&
                        !Modifier.isAbstract(type.modifiers) && !type.name.startsWith("java.") &&
                        !type.name.startsWith("kotlin.") && !type.name.startsWith("org.bukkit.")
                }, object : TypeSerializer<Any> by objects {
                    override fun deserialize(type: Type, node: ConfigurationNode): Any {
                        if (!node.isMap) throw SerializationException(node, type, "Ожидается YAML-секция")
                        return objects.deserialize(type, node)
                    }
                })
            }
}
