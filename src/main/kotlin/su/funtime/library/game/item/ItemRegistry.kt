package su.funtime.library.game.item

import io.papermc.paper.registry.RegistryAccess
import io.papermc.paper.registry.RegistryKey
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.spongepowered.configurate.BasicConfigurationNode
import org.spongepowered.configurate.ConfigurationNode
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import su.funtime.library.configuration.serializer.type.DurationSerializer
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.expression.ExpressionEngine
import su.funtime.library.expression.ExpressionValue
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.pdc.PdcContainer
import su.funtime.library.pdc.PdcKey
import su.funtime.library.pdc.pdcKey
import su.funtime.library.text.TextFormatter
import su.funtime.library.validation.Validator
import su.funtime.library.validation.rule.impl.matches
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.UUID

class ItemRegistry(
    private val engine: ExpressionEngine,
    private val file: Path? = null
) {
    private val identifier = Validator<String> { matches(Regex("[a-z0-9._-]+"), "Недопустимый ID предмета") }
    private val registered = mutableMapOf<String, ItemTemplate>()
    private var loaded = emptyMap<String, ItemTemplate>()

    val ids get() = registered.keys + loaded.keys
    operator fun get(id: String) = registered[id] ?: loaded[id]
    operator fun contains(id: String) = get(id) != null

    fun register(id: String, template: ItemTemplate) {
        identifier.validateOrThrow(id)
        registered[id] = template
    }

    fun unregister(id: String): Boolean {
        if (registered.remove(id) != null) return true
        if (id !in loaded) return false
        loaded = loaded - id
        return true
    }

    fun create(id: String, vararg args: Pair<String, Any>) = create(id, ExpressionContext(variables = mapOf(*args)))
    fun create(id: String, context: ExpressionContext) =
        requireNotNull(get(id)) { "Неизвестный предмет «$id»" }.create(context)

    fun reload(path: Path? = file): Result<Unit> = try {
        val source = requireNotNull(path) { "Не указан путь к файлу предметов" }
        val options = LoaderOptions().apply {
            isAllowDuplicateKeys = false
            maxAliasesForCollections = 0
        }
        val data = Files.newBufferedReader(source).use { Yaml(SafeConstructor(options)).load<Any>(it) }
        require(data is Map<*, *>) { "Ожидается раздел предметов в $source" }
        val next = mutableMapOf<String, ItemTemplate>()
        for ((key, value) in data) {
            require(key is String && value is Map<*, *>) { "Некорректный шаблон «$key»" }
            identifier.validateOrThrow(key)
            try {
                next[key] = parse(BasicConfigurationNode.root().raw(value))
            } catch (error: Exception) {
                throw IllegalArgumentException("Ошибка шаблона «$key»: ${error.message}", error)
            }
        }
        loaded = next
        Result.success(Unit)
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun parse(node: ConfigurationNode): ItemTemplate {
        val material = requireNotNull(Material.matchMaterial(node.node("material").text())) { "Неизвестный материал" }
        require(material.isItem && !material.isAir) { "Материал $material не является предметом" }
        val amount = node.node("amount").let {
            if (it.virtual()) null else it.dynamic({ intValue().also(::checkAmount) }, { asInt().also(::checkAmount) })
        }
        val name = node.node("name").takeUnless { it.virtual() }?.text()
        val itemName = node.node("item-name").takeUnless { it.virtual() }?.text()
        val lore = node.node("lore").takeUnless { it.virtual() }?.let {
            require(it.isList) { "Описание должно быть списком строк" }
            it.childrenList().map { line -> line.text() }
        }
        val unbreakable = node.node("unbreakable").takeUnless { it.virtual() }
            ?.dynamic({ booleanValue() }, { asBoolean() })
        val enchants = node.section("enchantments").map { (id, level) ->
            val key = requireNotNull(NamespacedKey.fromString(id.toString().lowercase())) { "Неверный ключ $id" }
            val enchant = requireNotNull(RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(key)) { "Неизвестное зачарование $id" }
            fun checked(value: Int) = value.also { require(it in 1..255) { "Неверный уровень зачарования $id" } }
            enchant to level.dynamic({ checked(intValue()) }, { checked(asInt()) })
        }
        val tags = node.section("pdc").map { (id, spec) ->
            val key = requireNotNull(NamespacedKey.fromString(id.toString())) { "Неверный ключ PDC $id" }
            tag(key, spec)
        }
        val fields = setOf("material", "amount", "name", "item-name", "lore", "unbreakable", "enchantments", "pdc")
        val variables = node.childrenMap().filterKeys { it !in fields }.map { (key, field) ->
            require(field.isMap && field.childrenMap().keys == setOf("expression")) { "Неизвестное поле $key" }
            key.toString() to engine.compile(field.node("expression").text())
        }
        return ItemTemplate(material) { context ->
            val args = context.variables.toMutableMap()
            val resolved = context.copy(variables = args)
            for ((key, expression) in variables) args[key] = expression.evaluate(resolved).asDecimal()
            val placeholders = PlaceholderContext(player = context.player, values = args, data = context.data)
            amount?.let { amount(it(resolved)) }
            name?.let { name(TextFormatter.miniMessage(it, placeholders)) }
            itemName?.let { itemName(TextFormatter.miniMessage(it, placeholders)) }
            lore?.let { lines -> lore(lines.map { TextFormatter.miniMessage(it, placeholders) }) }
            unbreakable?.let { unbreakable(it(resolved)) }
            enchants.forEach { (type, level) -> enchantment(type, level(resolved)) }
            if (tags.isNotEmpty()) pdc { tags.forEach { it(this, resolved) } }
        }
    }

    private fun tag(key: NamespacedKey, spec: ConfigurationNode): (PdcContainer, ExpressionContext) -> Unit {
        require(spec.isMap && spec.node("value").virtual() != spec.node("expression").virtual()) { "Для $key укажите либо value, либо expression" }
        require(spec.childrenMap().keys.all { it in setOf("type", "value", "expression") }) { "Неизвестный параметр PDC $key" }
        val value = spec.node("value").takeUnless { it.virtual() } ?: spec
        fun <T : Any> bind(key: PdcKey<T>, resolve: (ExpressionContext) -> T):
            (PdcContainer, ExpressionContext) -> Unit = { data, context -> data[key] = resolve(context) }

        return when (val type = spec.node("type").text().lowercase()) {
            "string" -> bind(pdcKey<String>(key), value.dynamic({ text() }, { asString() }))
            "boolean" -> bind(pdcKey<Boolean>(key), value.dynamic({ booleanValue() }, { asBoolean() }))
            "int", "integer" -> bind(pdcKey<Int>(key), value.dynamic({ intValue() }, { asInt() }))
            "long" -> bind(pdcKey<Long>(key), value.dynamic({ decimal().longValueExact() }, { asLong() }))
            "double" -> bind(pdcKey<Double>(key), value.dynamic(
                { decimal().toDouble().also { require(it.isFinite()) { "Число вне диапазона Double" } } },
                { asDouble() }
            ))
            "float" -> bind(pdcKey<Float>(key), value.dynamic({ decimal().toFloat().checked() }, { asDouble().toFloat().checked() }))
            "byte" -> bind(pdcKey<Byte>(key), value.dynamic({ decimal().byteValueExact() }, { asDecimal().byteValueExact() }))
            "short" -> bind(pdcKey<Short>(key), value.dynamic({ decimal().shortValueExact() }, { asDecimal().shortValueExact() }))
            "uuid" -> bind(pdcKey<UUID>(key), value.dynamic({ UUID.fromString(text()) }, { UUID.fromString(asString()) }))
            "duration" -> bind(pdcKey<Duration>(key), value.dynamic(
                { duration() },
                { BasicConfigurationNode.root().raw(asString()).duration() }
            ))
            else -> error("Неизвестный тип PDC «$type» для $key")
        }
    }

    private fun <T> ConfigurationNode.dynamic(
        literal: ConfigurationNode.() -> T,
        expression: ExpressionValue.() -> T
    ): (ExpressionContext) -> T {
        if (isMap) {
            require(childrenMap().keys.all { it == "expression" || it == "type" }) { "Некорректное поле выражения" }
            val compiled = engine.compile(node("expression").text())
            return { compiled.evaluate(it).expression() }
        }
        val constant = literal()
        return { constant }
    }

    private fun ConfigurationNode.duration(): Duration = DurationSerializer().read(this).also {
        require(!it.isNegative) { "Длительность не может быть отрицательной" }
    }

    private fun checkAmount(amount: Int) = require(amount in 1..99) { "Количество должно быть от 1 до 99" }
    private fun Float.checked() = also { require(it.isFinite()) { "Число вне диапазона Float" } }
    private fun ConfigurationNode.text() = requireNotNull(raw() as? String) { "Ожидается строка в ${path()}" }
    private fun ConfigurationNode.booleanValue() = requireNotNull(raw() as? Boolean) { "Ожидается true или false в ${path()}" }
    private fun ConfigurationNode.decimal() = requireNotNull((raw() as? Number)?.toString()?.toBigDecimalOrNull()) {
        "Ожидается число в ${path()}"
    }
    private fun ConfigurationNode.intValue() = decimal().intValueExact()
    private fun ConfigurationNode.section(name: String): Map<Any, ConfigurationNode> {
        val section = node(name)
        require(section.virtual() || section.isMap) { "Ожидается раздел $name" }
        return section.childrenMap()
    }
}
