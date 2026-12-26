package su.funtime.library.game.entity

import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.attribute.Attribute
import org.bukkit.entity.*
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import su.funtime.library.extension.pdc
import su.funtime.library.pdc.PdcContainer
import su.funtime.library.text.TextFormatter
import kotlin.time.Duration

internal fun entityThread() = check(Bukkit.isPrimaryThread()) { "Работа с сущностями доступна только в основном потоке" }

internal fun validateAttribute(attribute: Attribute, value: Double) {
    val range = when (attribute) {
        Attribute.MAX_HEALTH -> 1.0..1024.0
        Attribute.SCALE -> 0.0625..16.0
        Attribute.ARMOR -> 0.0..30.0
        Attribute.ARMOR_TOUGHNESS -> 0.0..20.0
        Attribute.KNOCKBACK_RESISTANCE -> 0.0..1.0
        Attribute.FOLLOW_RANGE -> 0.0..2048.0
        Attribute.ATTACK_DAMAGE -> 0.0..2048.0
        Attribute.MOVEMENT_SPEED -> 0.0..1024.0
        else -> null
    }
    require(value.isFinite() && (range == null || value in range)) { "Недопустимое значение атрибута $attribute — $value" }
}

class EntityBuilder<T : Entity> internal constructor() {
    private val attributes = linkedMapOf<Attribute, Double>()
    private val changes = mutableListOf<T.() -> Unit>()
    private var current: Double? = null

    fun configure(block: T.() -> Unit) { changes += block }
    private fun living(block: LivingEntity.() -> Unit) = configure {
        require(this is LivingEntity) { "Для $type требуется живая сущность" }
        block()
    }
    private fun mob(block: Mob.() -> Unit) = configure {
        require(this is Mob) { "Настройка доступна только для мобов, получен $type" }
        block()
    }

    fun name(value: String) = name(TextFormatter.miniMessage(value))
    fun name(value: Component) = configure { customName(value) }
    fun nameVisible(value: Boolean) = configure { isCustomNameVisible = value }
    fun silent(value: Boolean) = configure { isSilent = value }
    fun glowing(value: Boolean) = configure { isGlowing = value }
    fun gravity(value: Boolean) = configure { setGravity(value) }
    fun invulnerable(value: Boolean) = configure { isInvulnerable = value }
    fun persistent(value: Boolean) = configure { isPersistent = value }
    fun ai(value: Boolean) = mob { setAI(value) }
    fun collidable(value: Boolean) = living { isCollidable = value }
    fun canPickupItems(value: Boolean) = mob { canPickupItems = value }
    fun removeWhenFarAway(value: Boolean) = mob { isPersistenceRequired = !value }
    fun pdc(block: PdcContainer.() -> Unit) = configure { pdc.edit(block) }
    fun tags(vararg names: String) = configure {
        for (tag in names) require(tag.isNotBlank() && (tag in scoreboardTags || addScoreboardTag(tag))) {
            "Не удалось добавить тег «$tag»"
        }
    }

    fun health(value: Double) {
        require(value.isFinite() && value > 0) { "Здоровье должно быть положительным" }
        current = value
    }

    fun attribute(key: Attribute, value: Double) {
        validateAttribute(key, value)
        attributes[key] = value
    }

    fun maxHealth(value: Double) = attribute(Attribute.MAX_HEALTH, value)
    fun damage(value: Double) = attribute(Attribute.ATTACK_DAMAGE, value)
    fun movementSpeed(value: Double) = attribute(Attribute.MOVEMENT_SPEED, value)
    fun armor(value: Double) = attribute(Attribute.ARMOR, value)
    fun followRange(value: Double) = attribute(Attribute.FOLLOW_RANGE, value)
    fun scale(value: Double) = attribute(Attribute.SCALE, value)
    fun knockbackResistance(value: Double) = attribute(Attribute.KNOCKBACK_RESISTANCE, value)

    fun equipment(block: Equipment.() -> Unit) = Equipment().block()
    fun effects(block: Effects.() -> Unit) = Effects().block()

    inner class Equipment internal constructor() {
        fun set(slot: EquipmentSlot, item: ItemStack) = living {
            requireNotNull(equipment) { "У $type нет экипировки" }.setItem(slot, item.clone())
        }

        fun dropChance(slot: EquipmentSlot, chance: Float) {
            require(chance in 0f..1f) { "Шанс выпадения должен быть от 0 до 1" }
            mob { equipment.setDropChance(slot, chance) }
        }

        fun helmet(item: ItemStack) = set(EquipmentSlot.HEAD, item)
        fun helmet(material: Material) = helmet(ItemStack.of(material))
        fun helmetDropChance(value: Float) = dropChance(EquipmentSlot.HEAD, value)
        fun chestplate(item: ItemStack) = set(EquipmentSlot.CHEST, item)
        fun chestplate(material: Material) = chestplate(ItemStack.of(material))
        fun chestplateDropChance(value: Float) = dropChance(EquipmentSlot.CHEST, value)
        fun leggings(item: ItemStack) = set(EquipmentSlot.LEGS, item)
        fun leggings(material: Material) = leggings(ItemStack.of(material))
        fun leggingsDropChance(value: Float) = dropChance(EquipmentSlot.LEGS, value)
        fun boots(item: ItemStack) = set(EquipmentSlot.FEET, item)
        fun boots(material: Material) = boots(ItemStack.of(material))
        fun bootsDropChance(value: Float) = dropChance(EquipmentSlot.FEET, value)
        fun mainHand(item: ItemStack) = set(EquipmentSlot.HAND, item)
        fun mainHand(material: Material) = mainHand(ItemStack.of(material))
        fun mainHandDropChance(value: Float) = dropChance(EquipmentSlot.HAND, value)
        fun offHand(item: ItemStack) = set(EquipmentSlot.OFF_HAND, item)
        fun offHand(material: Material) = offHand(ItemStack.of(material))
        fun offHandDropChance(value: Float) = dropChance(EquipmentSlot.OFF_HAND, value)
    }

    inner class Effects internal constructor() {
        fun add(effect: PotionEffect) = living {
            require(addPotionEffect(effect)) { "Не удалось применить эффект ${effect.type} к $type" }
        }

        fun add(type: PotionEffectType, duration: Duration, amplifier: Int = 0,
                ambient: Boolean = false, particles: Boolean = true, icon: Boolean = true) {
            val ticks = duration.inWholeMilliseconds / 50
            require(ticks in 1..Int.MAX_VALUE.toLong() && amplifier in 0..255) { "Неверная длительность или сила эффекта $type" }
            add(PotionEffect(type, ticks.toInt(), amplifier, ambient, particles, icon))
        }
    }

    internal fun applyTo(target: T) {
        for ((key, value) in attributes) {
            val instance = requireNotNull((target as? LivingEntity)?.getAttribute(key)) {
                "Сущность ${target.type} не поддерживает атрибут $key"
            }
            instance.baseValue = value
        }
        changes.forEach { it(target) }
        current?.let { value ->
            require(target is LivingEntity) { "У ${target.type} нет здоровья" }
            val maximum = requireNotNull(target.getAttribute(Attribute.MAX_HEALTH)) { "Нет максимального здоровья" }.value
            require(value <= maximum) { "Здоровье $value превышает максимум $maximum" }
            target.health = value
        }
    }
}

inline fun <reified T : Entity> entity(location: Location, noinline block: EntityBuilder<T>.() -> Unit = {}) =
    EntitySpawner().spawn<T>(location, block = block)

fun entity(type: EntityType, location: Location, block: EntityBuilder<Entity>.() -> Unit = {}): Entity =
    EntitySpawner().spawn(type, location, block = block)
