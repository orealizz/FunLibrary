package su.funtime.library.game.entity

import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.attribute.Attribute
import org.bukkit.entity.*
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.Location
import org.bukkit.potion.PotionEffect
import su.funtime.library.configuration.ConfigurationFactory
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.expression.ExpressionEngine
import su.funtime.library.extension.pdc
import su.funtime.library.game.item.ItemRegistry
import su.funtime.library.pdc.PdcContainer
import su.funtime.library.pdc.PdcKey
import su.funtime.library.pdc.pdcKey
import su.funtime.library.text.TextFormatter
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Duration

private typealias Section = Map<*, *>
private typealias Setting = EntityBuilder<out Entity>.(ExpressionContext) -> Unit

class EntityRegistry(
    private val engine: ExpressionEngine,
    private val items: ItemRegistry,
    private val file: Path? = null,
    private val configs: ConfigurationFactory = ConfigurationFactory()
) {
    private val registered = linkedMapOf<String, EntityTemplate<*>>()
    private var loaded = emptyMap<String, EntityTemplate<*>>()
    val keys get() = registered.keys + loaded.keys
    val values get() = registered.values + loaded.values

    fun register(template: EntityTemplate<*>, replace: Boolean = false) {
        require(replace || template.id !in this) { "Шаблон «${template.id}» уже зарегистрирован" }
        if (replace) loaded = loaded - template.id
        registered[template.id] = template
    }

    inline fun <reified T : Entity> register(id: String, replace: Boolean = false, noinline block: EntityBuilder<T>.() -> Unit) =
        EntityTemplate.create(id, block).also { register(it, replace) }

    fun unregister(id: String): Boolean {
        if (registered.remove(id) != null) return true
        if (id !in loaded) return false
        loaded = loaded - id
        return true
    }

    fun clear() {
        registered.clear()
        loaded = emptyMap()
    }

    fun getOrNull(id: String) = registered[id] ?: loaded[id]
    operator fun get(id: String) = requireNotNull(getOrNull(id)) { "Неизвестный шаблон «$id»" }
    operator fun contains(id: String) = getOrNull(id) != null
    fun spawn(id: String, location: Location, context: ExpressionContext = ExpressionContext()) = get(id).spawn(location, context)
    fun getTemplate(entity: Entity): EntityTemplate<*>? {
        entityThread()
        return entity.pdc[EntityKeys.ID]?.let(::getOrNull)?.takeIf { it.type.isInstance(entity) }
    }
    fun matches(entity: Entity, id: String) = getTemplate(entity)?.id == id
    fun isRegisteredEntity(entity: Entity) = getTemplate(entity) != null

    fun reload(path: Path? = file): Result<Unit> = try {
        entityThread()
        val root = configs.decode(Files.readString(requireNotNull(path) { "Не указан файл сущностей" }))
        val entries = section(root.node("entities").raw(), "entities")
        val next = linkedMapOf<String, EntityTemplate<*>>()
        for ((key, raw) in entries) {
            val id = text(key, "ID")
            require(id !in registered) { "Шаблон «$id» уже зарегистрирован в коде" }
            try {
                next[id] = parse(id, section(raw, id))
            } catch (error: Exception) {
                throw IllegalArgumentException("Ошибка в entities.$id — ${error.message}", error)
            }
        }
        loaded = next
        Result.success(Unit)
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun section(value: Any?, field: String): Section =
        requireNotNull(value as? Section) { "Ожидается секция $field" }

    private fun text(value: Any?, field: String) =
        requireNotNull((value as? String)?.takeIf { it.isNotBlank() }) { "Ожидается строка $field" }

    private fun flag(value: Any?, field: String) =
        requireNotNull(value as? Boolean) { "Ожидается логическое значение $field" }

    private fun only(data: Section, vararg fields: String) {
        for (key in data.keys) require(key in fields) { "Неизвестное поле «$key»" }
    }

    private fun parse(id: String, data: Section): EntityTemplate<*> {
        only(data, "type", "name", "name-visible", "health", "max-health", "attributes", "settings", "equipment", "effects", "tags", "pdc")
        val name = text(data["type"], "type")
        val type = requireNotNull(EntityType.entries.find { it.name.equals(name, true) }) { "Неизвестный тип $name" }
        val clazz = spawnClass(type)
        val living = LivingEntity::class.java.isAssignableFrom(clazz)
        val mob = Mob::class.java.isAssignableFrom(clazz)
        val actions = mutableListOf<Setting>()
        data["name"]?.let {
            val component = TextFormatter.miniMessage(text(it, "name"))
            actions += { name(component) }
        }
        data["name-visible"]?.let {
            val visible = flag(it, "name-visible")
            actions += { nameVisible(visible) }
        }
        for ((key, raw) in section(data["settings"] ?: emptyMap<String, Any>(), "settings")) {
            val value = flag(raw, "$key")
            if (key in listOf("ai", "can-pickup-items", "remove-when-far-away")) require(mob) { "$key доступно только мобам" }
            if (key == "collidable") require(living) { "Коллизии недоступны для $type" }
            val change: Setting = when (key) {
                "silent" -> { _ -> silent(value) }
                "glowing" -> { _ -> glowing(value) }
                "gravity" -> { _ -> gravity(value) }
                "invulnerable" -> { _ -> invulnerable(value) }
                "persistent" -> { _ -> persistent(value) }
                "collidable" -> { _ -> collidable(value) }
                "ai" -> { _ -> ai(value) }
                "can-pickup-items" -> { _ -> canPickupItems(value) }
                "remove-when-far-away" -> { _ -> removeWhenFarAway(value) }
                else -> error("Неизвестная настройка «$key»")
            }
            actions += change
        }
        val attributes = mutableMapOf<Any?, Any?>()
        data["attributes"]?.let { attributes.putAll(section(it, "attributes")) }
        data["max-health"]?.let {
            require("max-health" !in attributes) { "Максимальное здоровье задано дважды" }
            attributes["max-health"] = it
        }
        val defaults = if (living && type.hasDefaultAttributes()) type.defaultAttributes else null
        val seen = mutableSetOf<Attribute>()
        var maximum = defaults?.getAttribute(Attribute.MAX_HEALTH)?.value
        for ((key, raw) in attributes) {
            val attribute = requireNotNull(Registry.ATTRIBUTE.get(NamespacedKey.minecraft(text(key, "атрибут").replace('-', '_')))) {
                "Неизвестный атрибут $key"
            }
            require(seen.add(attribute)) { "Атрибут $key задан дважды" }
            require(defaults?.getAttribute(attribute) != null) { "Атрибут $key недоступен для $type" }
            if (attribute == Attribute.MAX_HEALTH) maximum = (raw as? Number)?.toDouble()
            if (raw is Section) {
                only(raw, "expression")
                val expression = engine.compile(text(raw["expression"], "expression"))
                actions += { context -> attribute(attribute, expression.evaluate(context).asDouble()) }
            } else {
                val value = requireNotNull(raw as? Number) { "Ожидается число для $key" }.toDouble()
                validateAttribute(attribute, value)
                actions += { attribute(attribute, value) }
            }
        }
        data["health"]?.let {
            val hp = requireNotNull(it as? Number) { "Ожидается числовое здоровье" }.toDouble()
            require(living && hp.isFinite() && hp > 0 && hp <= (maximum ?: Double.MAX_VALUE)) { "Неверное здоровье $hp для $type" }
            actions += { health(hp) }
        }
        data["equipment"]?.let {
            require(mob || ArmorStand::class.java.isAssignableFrom(clazz)) { "Экипировка недоступна для $type" }
            for ((key, raw) in section(it, "equipment")) {
                val slot = when (key) {
                    "main-hand" -> EquipmentSlot.HAND
                    "off-hand" -> EquipmentSlot.OFF_HAND
                    "helmet" -> EquipmentSlot.HEAD
                    "chestplate" -> EquipmentSlot.CHEST
                    "leggings" -> EquipmentSlot.LEGS
                    "boots" -> EquipmentSlot.FEET
                    else -> error("Неизвестный слот $key")
                }
                val entry = section(raw, "$key")
                only(entry, "material", "item", "drop-chance")
                require(("material" in entry) xor ("item" in entry)) { "Укажите material или item для $key" }
                val factory: (ExpressionContext) -> ItemStack = if ("item" in entry) {
                    val item = text(entry["item"], "item")
                    val template = requireNotNull(items[item]) { "Предмет «$item» не найден" }
                    template::create
                } else {
                    val material = Material.matchMaterial(text(entry["material"], "material"))
                    require(material != null && material.isItem && !material.isAir) { "Недопустимый материал в $key" }
                    val create: (ExpressionContext) -> ItemStack = { ItemStack.of(material) }
                    create
                }
                val chance = entry["drop-chance"]?.let { number ->
                    require(mob && number is Number && number.toDouble() in 0.0..1.0) { "Недопустимый шанс выпадения для $key" }
                    number.toFloat()
                }
                actions += { context ->
                    equipment {
                        set(slot, factory(context))
                        if (chance != null) dropChance(slot, chance)
                    }
                }
            }
        }
        data["effects"]?.let {
            require(living && it is List<*>) { "Ожидается список эффектов для живой сущности" }
            for (entry in it) {
                val effect = section(entry, "эффект")
                only(effect, "type", "duration", "amplifier", "ambient", "particles", "icon")
                val key = text(effect["type"], "type").lowercase()
                val potion = requireNotNull(Registry.MOB_EFFECT.get(NamespacedKey.minecraft(key))) { "Неизвестный эффект $key" }
                val ticks = requireNotNull(Duration.parseOrNull(text(effect["duration"], "duration"))) {
                    "Неверная длительность эффекта $key"
                }.inWholeMilliseconds / 50
                val amplifier = effect["amplifier"] ?: 0
                require(ticks in 1..Int.MAX_VALUE.toLong() && amplifier is Int && amplifier in 0..255) { "Неверная сила или длительность $key" }
                val value = PotionEffect(potion, ticks.toInt(), amplifier, flag(effect["ambient"] ?: false, "ambient"),
                    flag(effect["particles"] ?: true, "particles"), flag(effect["icon"] ?: true, "icon"))
                actions += { effects { add(value) } }
            }
        }
        data["tags"]?.let {
            require(it is List<*> && it.size <= 1024) { "Ожидается список до 1024 тегов" }
            val tags = it.map { tag -> text(tag, "тег") }.toTypedArray()
            actions += { tags(*tags) }
        }
        data["pdc"]?.let {
            for ((key, raw) in section(it, "pdc")) {
                val field = text(key, "ключ PDC")
                val entry = section(raw, field)
                only(entry, "type", "value")
                val kind = text(entry["type"], "type").uppercase()
                val value = entry["value"]
                if (field == "entity-id") {
                    require(kind == "STRING" && value == id) { "entity-id должен совпадать с ID шаблона" }
                    continue
                }
                require(field != "level" || kind == "INTEGER") { "Уровень должен иметь тип INTEGER" }
                val setter = pdcSetter(field, kind, value)
                actions += { pdc(setter) }
            }
        }
        return configured(id, clazz, actions)
    }

    private fun <T : Entity> configured(id: String, clazz: Class<T>, actions: List<Setting>) =
        EntityTemplate(id, clazz) { context -> actions.forEach { it(this, context) } }

    private fun pdcSetter(field: String, kind: String, value: Any?): PdcContainer.() -> Unit {
        val key = NamespacedKey("funlibrary", field)
        fun <V : Any> setter(key: PdcKey<V>, v: V): PdcContainer.() -> Unit = { set(key, v) }
        return when {
            kind == "STRING" && value is String -> setter(pdcKey<String>(key), value)
            kind == "INTEGER" && value is Int -> setter(pdcKey<Int>(key), value)
            kind == "BOOLEAN" && value is Boolean -> setter(pdcKey<Boolean>(key), value)
            kind == "LONG" && (value is Long || value is Int) -> setter(pdcKey<Long>(key), (value as Number).toLong())
            kind == "DOUBLE" && value is Number && value.toDouble().isFinite() -> setter(pdcKey<Double>(key), value.toDouble())
            kind == "FLOAT" && value is Number && value.toFloat().isFinite() -> setter(pdcKey<Float>(key), value.toFloat())
            kind == "BYTE" && value is Int && value in -128..127 -> setter(pdcKey<Byte>(key), value.toByte())
            kind == "SHORT" && value is Int && value in -32768..32767 -> setter(pdcKey<Short>(key), value.toShort())
            else -> error("Неизвестный тип или неверное значение PDC $field ($kind)")
        }
    }
}
