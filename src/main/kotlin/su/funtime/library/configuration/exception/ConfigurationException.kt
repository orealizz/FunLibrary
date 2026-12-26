package su.funtime.library.configuration.exception

import java.nio.file.Path

class ConfigurationException(val path: Path, cause: Exception) :
    RuntimeException("Ошибка конфигурации $path — ${cause.message}", cause)
