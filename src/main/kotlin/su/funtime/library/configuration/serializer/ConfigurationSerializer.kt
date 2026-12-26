package su.funtime.library.configuration.serializer

import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.serialize.SerializationException
import org.spongepowered.configurate.serialize.TypeSerializer
import java.lang.reflect.Type

abstract class ConfigurationSerializer<T : Any> : TypeSerializer<T> {
    abstract fun read(node: ConfigurationNode): T
    abstract fun write(node: ConfigurationNode, value: T)

    final override fun deserialize(type: Type, node: ConfigurationNode): T = try {
        read(node)
    } catch (error: Exception) {
        throw SerializationException(node, type, error)
    }

    final override fun serialize(type: Type, obj: T?, node: ConfigurationNode) {
        if (obj == null) node.raw(null) else write(node, obj)
    }
}
