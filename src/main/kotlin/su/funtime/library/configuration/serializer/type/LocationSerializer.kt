package su.funtime.library.configuration.serializer.type

import org.bukkit.Bukkit
import org.bukkit.Location
import org.spongepowered.configurate.ConfigurationNode
import su.funtime.library.configuration.serializer.ConfigurationSerializer

class LocationSerializer : ConfigurationSerializer<Location>() {
    override fun read(node: ConfigurationNode): Location {
        val name = requireNotNull(node.node("world").string) { "Не указан мир" }
        val world = requireNotNull(Bukkit.getWorld(name)) { "Мир $name не загружен" }
        fun number(key: String) = requireNotNull(node.node(key).get(Double::class.javaObjectType)) { "Не задано поле $key" }
        return Location(world, number("x"), number("y"), number("z"),
            node.node("yaw").float, node.node("pitch").float).also { it.checkFinite() }
    }

    override fun write(node: ConfigurationNode, value: Location) {
        value.checkFinite()
        node.raw(mapOf("world" to requireNotNull(value.world).name, "x" to value.x, "y" to value.y,
            "z" to value.z, "yaw" to value.yaw, "pitch" to value.pitch))
    }
}
