package su.funtime.library.game.item

import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import su.funtime.library.extension.edit
import java.util.Base64

object ItemFactory {
    fun create(material: Material, block: ItemBuilder.() -> Unit = {}): ItemStack {
        require(material.isItem && !material.isAir) { "Материал $material не является предметом" }
        return ItemStack.of(material).edit(block)
    }

    fun create(source: ItemStack, block: ItemBuilder.() -> Unit = {}) = source.clone().edit(block)
    fun create(source: ItemStack, material: Material, block: ItemBuilder.() -> Unit = {}): ItemStack {
        require(material.isItem && !material.isAir) { "Материал $material не является предметом" }
        return source.withType(material).edit(block)
    }

    fun create(template: ItemTemplate, vararg arguments: Pair<String, Any>) = template.create(*arguments)
    fun create(bytes: ByteArray) = ItemStack.deserializeBytes(bytes)
    fun fromBase64(value: String) = create(Base64.getDecoder().decode(value))
    fun fromMap(data: Map<String, Any>) = ItemStack.deserialize(data)
}
