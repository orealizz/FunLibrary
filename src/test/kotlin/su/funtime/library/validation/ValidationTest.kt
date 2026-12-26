package su.funtime.library.validation

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import su.funtime.library.validation.exception.ValidationException
import su.funtime.library.validation.rule.impl.*

class ValidationTest {
    data class Settings(val port: Int, val names: List<String>, val host: String?)

    private val validator = Validator<Settings> {
        field(Settings::port) { between(1, 65535) }
        field(Settings::names) {
            notEmpty()
            unique()
            each { playerName() }
        }
        field(Settings::host) { required { notBlank() } }
    }

    @Test fun collectsErrors() {
        val result = validator.validate(Settings(0, listOf("Steve", "!"), null), "config")
        assertEquals(listOf("config.port", "config.names[1]", "config.host"), result.errors.map { it.path })
        assertThrows(ValidationException::class.java) { result.throwIfInvalid() }
    }

    @Test fun reusable() {
        assertTrue(validator.validate(Settings(0, emptyList(), "")).isInvalid)
        assertTrue(validator.validate(Settings(25565, listOf("Steve"), "localhost")).isValid)
    }

    @Test fun boundaries() {
        val rule = Validator<Double> { between(0.0, 1.0) }
        assertTrue(rule.validate(1.0).isValid)
        assertTrue(rule.validate(Double.NaN).isInvalid)
    }

    @Test fun customRule() {
        val rule = Validator<Int> {
            rule { value, ctx -> if (value % 2 != 0) ctx.error("Нужно чётное число", "odd") }
        }
        assertEquals("odd", rule.validate(3).errors.single().code)
    }
}
