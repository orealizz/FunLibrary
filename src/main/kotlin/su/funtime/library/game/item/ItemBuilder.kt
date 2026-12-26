package su.funtime.library.game.item

import com.destroystokyo.paper.profile.ProfileProperty
import io.papermc.paper.block.TileStateInventoryHolder
import io.papermc.paper.datacomponent.DataComponentType
import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.datacomponent.item.ResolvableProfile
import net.kyori.adventure.text.Component
import org.bukkit.Color
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.block.banner.Pattern
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemRarity
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.*
import org.bukkit.inventory.meta.components.CustomModelDataComponent
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionType
import su.funtime.library.pdc.PdcContainer
import su.funtime.library.extension.editPdc
import su.funtime.library.text.TextFormat
import su.funtime.library.text.TextFormatter
import java.util.UUID

class ItemBuilder internal constructor(private val stack: ItemStack) {
    private val changes = mutableListOf<ItemMeta.() -> Unit>()

    private fun flush() {
        if (changes.isEmpty()) return
        val meta = requireNotNull(stack.itemMeta) { "У предмета нет метаданных" }
        for (change in changes) meta.change()
        check(stack.setItemMeta(meta)) { "Метаданные несовместимы с ${stack.type}" }
        changes.clear()
    }

    internal fun build(): ItemStack {
        flush()
        return stack
    }

    fun editMeta(change: ItemMeta.() -> Unit) {
        changes += change
    }

    inline fun <reified M : ItemMeta> meta(crossinline change: M.() -> Unit) {
        editMeta {
            require(this is M) { "Ожидаются метаданные ${M::class.java.simpleName}" }
            change(this)
        }
    }

    fun amount(value: Int) {
        require(value in 1..99) { "Количество должно быть от 1 до 99" }
        stack.amount = value
    }

    fun name(value: Component?) = editMeta { customName(value) }
    fun name(value: String, format: TextFormat = TextFormat.MINI_MESSAGE) = name(TextFormatter.format(value, format))
    fun itemName(value: Component?) = editMeta { itemName(value) }
    fun itemName(value: String, format: TextFormat = TextFormat.MINI_MESSAGE) = itemName(TextFormatter.format(value, format))
    fun lore(lines: List<Component>) = editMeta { lore(lines) }
    fun lore(vararg lines: String, format: TextFormat = TextFormat.MINI_MESSAGE) =
        lore(lines.map { TextFormatter.format(it, format) })
    fun lore(vararg lines: Component) = lore(lines.toList())
    fun clearLore() = editMeta { lore(null) }

    fun enchantment(enchantment: Enchantment, level: Int, unsafe: Boolean = true) = editMeta {
        require(level in 1..255 && (unsafe || level in enchantment.startLevel..enchantment.maxLevel)) {
            "Недопустимый уровень зачарования: $level"
        }
        check(getEnchantLevel(enchantment) == level || addEnchant(enchantment, level, unsafe)) {
            "Не удалось применить зачарование"
        }
    }

    fun removeEnchantment(enchantment: Enchantment) = editMeta { removeEnchant(enchantment) }
    fun clearEnchantments() = editMeta { removeEnchantments() }
    fun flags(vararg flags: ItemFlag) = editMeta { addItemFlags(*flags) }
    fun removeFlags(vararg flags: ItemFlag) = editMeta { removeItemFlags(*flags) }

    fun attribute(attribute: Attribute, modifier: AttributeModifier) = editMeta {
        require(addAttributeModifier(attribute, modifier)) { "Не удалось добавить модификатор атрибута" }
    }

    fun removeAttribute(attribute: Attribute, modifier: AttributeModifier? = null) = editMeta {
        if (modifier == null) removeAttributeModifier(attribute) else removeAttributeModifier(attribute, modifier)
    }

    fun damage(value: Int) = meta<Damageable> {
        require(value >= 0) { "Износ не может быть отрицательным" }
        damage = value
    }

    fun durability(remaining: Int) {
        flush()
        val maximum = requireNotNull(stack.getData(DataComponentTypes.MAX_DAMAGE)) {
            "У предмета нет прочности"
        }
        require(remaining in 0..maximum) { "Остаток прочности вне диапазона предмета" }
        stack.setData(DataComponentTypes.DAMAGE, maximum - remaining)
    }

    fun maxDamage(value: Int) = meta<Damageable> {
        require(value > 0) { "Прочность должна быть положительной" }
        setMaxStackSize(1)
        setMaxDamage(value)
    }

    fun maxStackSize(value: Int) = editMeta {
        require(value in 1..99) { "Размер стака должен быть от 1 до 99" }
        require(value == 1 || !(this is Damageable && hasMaxDamage())) { "Предмет с прочностью нельзя складывать" }
        setMaxStackSize(value)
    }

    fun unbreakable(value: Boolean = true) = editMeta { isUnbreakable = value }
    fun glint(value: Boolean?) = editMeta { setEnchantmentGlintOverride(value) }
    fun rarity(value: ItemRarity?) = editMeta { setRarity(value) }
    fun itemModel(key: NamespacedKey?) = editMeta { setItemModel(key) }
    fun tooltipStyle(key: NamespacedKey?) = editMeta { setTooltipStyle(key) }

    fun customModelData(value: Int) = customModelData {
        require(value.toFloat().toLong() == value.toLong()) { "Значение модели теряет точность при переводе во Float" }
        floats = listOf(value.toFloat()) + floats.drop(1)
    }
    fun customModelData(change: CustomModelDataComponent.() -> Unit) = editMeta {
        setCustomModelDataComponent(customModelDataComponent.apply(change))
    }

    fun pdc(block: PdcContainer.() -> Unit) = editMeta { editPdc(block) }

    fun <T : Any> data(type: DataComponentType.Valued<T>, value: T) {
        flush()
        stack.setData(type, value)
    }

    fun data(type: DataComponentType.NonValued) {
        flush()
        stack.setData(type)
    }

    fun unsetData(type: DataComponentType) {
        flush()
        stack.unsetData(type)
    }

    fun resetData(type: DataComponentType) {
        flush()
        stack.resetData(type)
    }

    fun headTexture(base64: String) {
        require(stack.type == Material.PLAYER_HEAD) { "Текстуру можно установить только на голову игрока" }
        require(base64.isNotBlank()) { "Текстура головы не задана" }
        val profile = ResolvableProfile.resolvableProfile()
            .uuid(UUID.nameUUIDFromBytes(base64.toByteArray()))
            .addProperty(ProfileProperty("textures", base64)).build()
        data(DataComponentTypes.PROFILE, profile)
    }

    fun potion(base: PotionType?, vararg effects: PotionEffect) = meta<PotionMeta> {
        basePotionType = base
        effects.forEach { addCustomEffect(it, true) }
    }

    fun book(title: Component, author: Component, pages: List<Component>) = meta<BookMeta> {
        title(title)
        author(author)
        pages(pages)
    }

    fun banner(vararg patterns: Pattern) = meta<BannerMeta> { setPatterns(patterns.toList()) }
    fun leatherColor(color: Color) = meta<LeatherArmorMeta> { setColor(color) }
    fun bundle(items: List<ItemStack>) = meta<BundleMeta> { setItems(items) }

    fun contents(vararg items: ItemStack?) = meta<BlockStateMeta> {
        val state = blockState
        require(state is TileStateInventoryHolder) { "Этот блок не содержит инвентарь" }
        val inventory = state.snapshotInventory
        require(items.size <= inventory.size) { "Слишком много предметов для контейнера" }
        inventory.contents = Array(inventory.size) { items.getOrNull(it)?.clone() }
        blockState = state
    }
}

fun item(material: Material, block: ItemBuilder.() -> Unit = {}) = ItemFactory.create(material, block)
