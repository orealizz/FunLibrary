package su.funtime.library.configuration.annotation

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class ConfigFile(val value: String)

typealias ConfigurationFile = ConfigFile
