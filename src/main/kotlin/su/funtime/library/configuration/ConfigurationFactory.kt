package su.funtime.library.configuration

import org.bukkit.configuration.ConfigurationSection
import org.bukkit.configuration.file.YamlConfiguration
import org.spongepowered.configurate.CommentedConfigurationNode
import org.spongepowered.configurate.objectmapping.ObjectMapper
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import su.funtime.library.configuration.exception.ConfigurationException
import su.funtime.library.configuration.serializer.SerializerRegistry
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

class ConfigurationFactory(val serializers: SerializerRegistry = SerializerRegistry()) {
    private val mapper = ObjectMapper.factory()

    internal fun decode(input: String, options: org.spongepowered.configurate.ConfigurationOptions = serializers.options(mapper)): CommentedConfigurationNode {
        val loader = LoaderOptions().apply {
            isAllowDuplicateKeys = false
            maxAliasesForCollections = 0
        }
        val data = Yaml(SafeConstructor(loader)).load<Any>(input) ?: emptyMap<String, Any>()
        require(data is Map<*, *>) { "В корне YAML ожидается секция" }
        return CommentedConfigurationNode.root(options).raw(data)
    }

    internal fun <T : Configuration> read(path: Path, type: Class<T>, value: T? = null): T {
        try {
            val text = if (Files.exists(path)) Files.readString(path) else ""
            val options = serializers.options(mapper)
            val mapping = mapper.get(type)
            val input = decode(text, options)
            val current = mapping.load(input).also { it.validate() }
            val candidate = value?.also { it.validate() } ?: current
            fun encode(config: T) = CommentedConfigurationNode.root(options).also { mapping.save(config, it) }
            val output = encode(candidate)
            val previous = if (value == null) null else encode(current)
            val yaml = YamlConfiguration()
            yaml.options().parseComments(true).pathSeparator('\u0000')
            yaml.loadFromString(text)
            val header = if (text.isNotBlank() && text.lineSequence().all { it.isBlank() || it.trimStart().startsWith('#') }) {
                yaml.options().setHeader(emptyList()).setFooter(emptyList())
                text.trimEnd() + "\n"
            } else ""
            if (sync(yaml, output, previous, input)) {
                val rendered = header + yaml.saveToString()
                mapping.load(decode(rendered, options)).validate()
                replace(path, rendered)
            }
            return candidate
        } catch (error: Exception) {
            throw ConfigurationException(path, error)
        }
    }

    private fun sync(
        section: ConfigurationSection,
        node: CommentedConfigurationNode,
        previous: CommentedConfigurationNode?,
        input: CommentedConfigurationNode
    ): Boolean {
        var changed = false
        for (key in previous?.childrenMap().orEmpty().keys - node.childrenMap().keys) {
            section.set(key.toString(), null)
            changed = true
        }
        for ((key, child) in node.childrenMap()) {
            val name = key.toString()
            val missing = !section.contains(name)
            if (child.isMap) {
                val nested = section.getConfigurationSection(name) ?: run {
                    require(missing) { "Ожидается секция ${child.path()}" }
                    changed = true
                    section.createSection(name)
                }
                if (sync(nested, child, previous?.node(key), input.node(key))) changed = true
            } else {
                val raw = if (!missing && previous == null && child.isList) input.node(key).raw() else child.raw()
                require(missing || child.isList == section.isList(name)) { "Неверная структура в ${child.path()}" }
                if (missing || (previous != null || child.isList) && section.get(name) != raw) {
                    section.set(name, raw)
                    changed = true
                }
            }
            if (missing) child.comment()?.let { section.setComments(name, it.lines()) }
        }
        return changed
    }

    private fun replace(path: Path, text: String) {
        Files.createDirectories(path.parent)
        val temp = Files.createTempFile(path.parent, ".funlibrary-", ".tmp")
        try {
            Files.writeString(temp, text)
            Files.move(temp, path, ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temp)
        }
    }
}