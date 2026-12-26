package su.funtime.library.utility

import org.slf4j.Logger

class LoggerUtility(private val logger: Logger) {
    fun info(message: String) {
        logger.info("[#] $message")
    }

    fun info(message: String, vararg arguments: Any?) {
        logger.info("[#] $message", *arguments)
    }

    fun warning(message: String) {
        logger.warn("[!] $message")
    }

    fun warning(message: String, vararg arguments: Any?) {
        logger.warn("[!] $message", *arguments)
    }

    fun error(message: String) {
        logger.error("[*] $message")
    }

    fun error(message: String, vararg arguments: Any?) {
        logger.error("[*] $message", *arguments)
    }

    fun error(message: String, cause: Throwable) {
        logger.error("[*] $message", cause)
    }
}
