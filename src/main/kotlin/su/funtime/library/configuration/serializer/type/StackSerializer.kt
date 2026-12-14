package su.funtime.library.configuration.serializer.type

import org.bukkit.inventory.ItemStack
import org.spongepowered.configurate.ConfigurationNode
import su.funtime.library.configuration.serializer.ConfigurationSerializer
import java.util.Base64

class StackSerializer : ConfigurationSerializer<ItemStack>() {
    override fun read(node: ConfigurationNode): ItemStack =
        ItemStack.deserializeBytes(Base64.getDecoder().decode(requireNotNull(node.string)))

    override fun write(node: ConfigurationNode, value: ItemStack) {
        node.raw(Base64.getEncoder().encodeToString(value.serializeAsBytes()))
    }
}
