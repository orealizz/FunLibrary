package su.funtime.library.configuration

import org.bukkit.plugin.java.JavaPlugin
import su.funtime.library.configuration.annotation.ConfigFile
import java.nio.file.Path
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

class ConfigurationManager(
    directory: Path,
    val factory: ConfigurationFactory = ConfigurationFactory()
) {
    constructor(plugin: JavaPlugin) : this(plugin.dataFolder.toPath())

    private val root = directory.toAbsolutePath().normalize()
    private val files = linkedMapOf<Path, ConfigHandle<*>>()
    val serializers get() = factory.serializers

    inline fun <reified T : Configuration> load(path: String? = null): ConfigHandle<T> =
        load(T::class.java, path)

    @Synchronized
    @JvmOverloads
    fun <T : Configuration> load(type: Class<T>, path: String? = null): ConfigHandle<T> {
        val name = requireNotNull(path ?: type.getAnnotation(ConfigFile::class.java)?.value) {
            "Укажите путь к файлу или добавьте @ConfigFile для ${type.simpleName}"
        }
        val relative = Path.of(name)
        val file = root.resolve(relative).normalize()
        require(!relative.isAbsolute && file != root && file.startsWith(root)) { "Недопустимый путь: $name" }
        val handle = files.getOrPut(file) { ConfigHandle(file, type, factory) }
        require(handle.type == type) { "Файл $name уже загружен как ${handle.type.simpleName}" }
        @Suppress("UNCHECKED_CAST")
        return handle as ConfigHandle<T>
    }

    @Synchronized
    fun reloadAll(): Map<Path, Result<Configuration>> =
        files.mapValues { (_, handle) -> handle.reload() }
}

class ConfigHandle<T : Configuration> internal constructor(
    val path: Path,
    internal val type: Class<T>,
    private val factory: ConfigurationFactory
) : ReadOnlyProperty<Any?, T> {
    @Volatile
    var value: T = factory.read(path, type)
        private set

    override fun getValue(thisRef: Any?, property: KProperty<*>) = value

    @Synchronized
    fun reload(): Result<T> = try {
        Result.success(factory.read(path, type).also { value = it })
    } catch (error: Exception) {
        Result.failure(error)
    }

    @Synchronized
    fun save() {
        factory.read(path, type, value)
    }
}
