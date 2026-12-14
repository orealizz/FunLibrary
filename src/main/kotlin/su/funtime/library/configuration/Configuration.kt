package su.funtime.library.configuration

abstract class Configuration {
    open fun validate() = Unit
}
