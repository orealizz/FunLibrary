package su.funtime.library.expression

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import su.funtime.library.expression.ExpressionValue.Type.NUMBER
import su.funtime.library.expression.ExpressionValue.Type.STRING
import su.funtime.library.expression.exception.ExpressionException
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class ExpressionEngineTest {
    private val engine = ExpressionEngine()

    @Test fun arithmeticAndNativeFunctions() {
        val damage = engine.compile("base_damage * (1 + level * 0.15)")
        assertEquals(17.5, damage.evaluate("base_damage" to 10.0, "level" to 5).asDouble())
        assertEquals(20, damage.evaluate(mapOf("level" to 0, "base_damage" to 20)).asInt())
        assertEquals(250, engine.evaluate("max(100, level * 50)", "level" to 5).asInt())
        assertEquals(1.23, engine.evaluate("round(1.234, 2)").asDouble())
        assertEquals(4, engine.evaluate("clamp(lerp(2, 10, 0.5), 1, 4)").asInt())
        assertEquals(9007199254740993L, engine.evaluate("9007199254740992 + 1").asLong())
    }

    @Test fun stringsAndConditions() {
        assertTrue(engine.evaluate("level >= 10 && balance >= 500", "level" to 15, "balance" to 1000).asBoolean())
        assertEquals("VIP", engine.evaluate("""if(flag, str_upper(name), "guest")""", "flag" to true, "name" to "vip").asString())
        assertFalse(engine.evaluate("false || 2 > 3").asBoolean())
        assertEquals(7, engine.evaluate("if(true, 7, health())").asInt())
    }

    @Test fun validationDoesNotRunFunctions() {
        val calls = AtomicInteger()
        engine.functions.register("double", 1) { _, args ->
            calls.incrementAndGet()
            args[0].asDouble() * 2
        }
        assertTrue(engine.validate("double(missing)").isSuccess)
        assertTrue(engine.validate("health() + 1 / 0").isSuccess)
        for (invalid in listOf("", "5 +", "missing_fn(1)", "double()", "double(1,2)", "random(1)", "health(2)")) {
            assertTrue(engine.validate(invalid).isFailure, invalid)
        }
        assertEquals(0, calls.get())
        assertEquals(10, engine.evaluate("double(5)").asInt())
        assertEquals(1, calls.get())
    }

    @Test fun registryChangesInvalidateCompiledFunctions() {
        engine.functions.register("extra", 0) { _, _ -> 1 }
        val expression = engine.compile("extra()")
        assertSame(expression, engine.compile("extra()"))
        assertEquals(1, expression.evaluate().asInt())
        engine.functions.register("EXTRA", 0) { _, _ -> 3 }
        assertNotSame(expression, engine.compile("extra()"))
        assertEquals(3, expression.evaluate().asInt())
        assertTrue(engine.functions.unregister("extra"))
        assertThrows(ExpressionException::class.java) { expression.evaluate() }
        assertFalse(engine.functions.unregister("extra"))
        assertThrows(IllegalArgumentException::class.java) { engine.functions.register("max", 0) { _, _ -> 0 } }
    }

    @Test fun cacheEvictsLeastRecentlyUsed() {
        val small = ExpressionEngine(2)
        val a = small.compile("1")
        val b = small.compile("2")
        assertSame(a, small.compile("1"))
        small.compile("3")
        assertNotSame(b, small.compile("2"))
        small.clearCache()
        assertNotSame(a, small.compile("1"))
    }

    @Test fun typedArgumentsAndFailures() {
        engine.functions.register("label", STRING, NUMBER) { _, args ->
            args[0].asString() + args[1].asInt()
        }
        assertEquals("A5", engine.evaluate("""label("A", 5)""").asString())
        val cause = IllegalStateException("Нет данных")
        engine.functions.register("fail", 0) { _, _ -> throw cause }
        val failure = assertThrows(ExpressionException::class.java) { engine.evaluate("fail()") }
        assertSame(cause, failure.cause?.cause)
        for ((source, text) in mapOf(
            "1 / 0" to "Деление на ноль",
            "x + 1" to "переменная",
            "missing_fn()" to "функция",
            "1 +" to "Синтаксическая",
            "health()" to "игрок",
            "clamp(1,2)" to "аргументов",
            "label(1, 2)" to "строка",
            "clamp(true,1,2)" to "число",
            "chance(101)" to "Вероятность"
        )) {
            val error = assertThrows(ExpressionException::class.java) { engine.evaluate(source) }
            assertTrue(error.message.orEmpty().contains(text), error.message)
        }
        assertThrows(ExpressionException::class.java) { engine.evaluate("1.2").asInt() }
        assertThrows(ExpressionException::class.java) { engine.evaluate("2").asBoolean() }
        assertThrows(ExpressionException::class.java) { engine.evaluate("true").asString() }
    }

    @Test fun numericFunctionsRejectImplicitZero() {
        for (source in listOf("""max("x", -1)""", "round(true, 1)", "round(1, 0.5)", """abs("bad")""", """"x" / 2""")) {
            assertThrows(ExpressionException::class.java, { engine.evaluate(source) }, source)
        }
        assertEquals(6, engine.evaluate("sum(values)", "values" to listOf(1, 2, 3)).asInt())
    }

    @Test fun playerFunctionsRequireContext() {
        for (source in listOf("health()", "max_health()", "level()", "food()", "online()",
            """permission("fun.vip")""", """has_item("STONE", 1)""", """placeholder("player_name")""")) {
            assertTrue(engine.validate(source).isSuccess, source)
            val error = assertThrows(ExpressionException::class.java) { engine.evaluate(source) }
            assertTrue(error.message.orEmpty().contains("игрок"), error.message)
        }
    }

    @Test fun randomRangesAndEndpoints() {
        assertTrue(engine.evaluate("chance(100)").asBoolean())
        assertFalse(engine.evaluate("chance(0)").asBoolean())
        assertEquals(7, engine.evaluate("random_int(7,7)").asInt())
        repeat(50) {
            assertTrue(engine.evaluate("random()").asDouble() in 0.0..<1.0)
            assertTrue(engine.evaluate("random(-1, 2)").asDouble() in -1.0..<2.0)
            assertTrue(engine.evaluate("random_int(-2, 3)").asInt() in -2..3)
        }
    }

    @Test fun variablesAndNestedContextsAreIsolated() {
        val formula = engine.compile("x + y")
        assertEquals(5, formula.evaluate("x" to 2, "y" to 3).asInt())
        assertThrows(ExpressionException::class.java) { formula.evaluate("x" to 4) }
        engine.functions.register("bonus", 0) { context, _ -> context.data.getValue("points") }
        engine.functions.register("nested", 0) { _, _ ->
            engine.evaluate("bonus()", ExpressionContext(data = mapOf("points" to 100))).asInt()
        }
        assertEquals(104, engine.evaluate("bonus() + nested() + bonus()", ExpressionContext(data = mapOf("points" to 2))).asInt())
        assertThrows(ExpressionException::class.java) { engine.evaluate("bonus()") }
    }

    @Test fun lazyProvidersAndOverrides() {
        val calls = AtomicInteger()
        val formula = engine.compile("bonus + BONUS")
        engine.variables.register("Bonus") { calls.incrementAndGet() }
        assertTrue(engine.validate("bonus").isSuccess)
        assertEquals(0, engine.evaluate("if(false, bonus, 0)").asInt())
        assertEquals(8, formula.evaluate("bonus" to 4).asInt())
        assertEquals(0, calls.get())
        assertEquals(2, formula.evaluate().asInt())
        assertEquals(4, formula.evaluate().asInt())
        engine.variables.constant("BONUS", 10)
        assertEquals(20, formula.evaluate().asInt())
        assertTrue(engine.variables.unregister("bonus"))
        assertThrows(ExpressionException::class.java) { formula.evaluate() }
    }

    @Test fun playerAndInvalidVariables() {
        engine.variables.registerPlayer("player_hp") { health }
        assertTrue("PLAYER_HP" in engine.variables)
        val error = assertThrows(ExpressionException::class.java) { engine.evaluate("player_hp") }
        assertTrue(error.message.orEmpty().contains("игрок"))
        assertThrows(IllegalArgumentException::class.java) { engine.variables.constant("true", 3) }
        assertThrows(IllegalArgumentException::class.java) { engine.variables.constant("bad name", 3) }
        engine.variables.clear()
        assertFalse("player_hp" in engine.variables)
    }

    @Test fun providersUseOneSnapshotPerEvaluation() {
        engine.variables.constant("second", 2)
        engine.variables.register("first") {
            engine.variables.constant("second", 7)
            1
        }
        val formula = engine.compile("first + second")
        assertEquals(3, formula.evaluate().asInt())
        assertEquals(8, formula.evaluate().asInt())
    }

    @Test fun concurrentCopiesHaveIndependentVariablesAndData() {
        engine.functions.register("bonus", 0) { context, _ -> context.data.getValue("points") }
        engine.variables.register("points") { it.data.getValue("points") }
        val expression = engine.compile("x * 10000 + bonus() + points - x")
        val pool = Executors.newFixedThreadPool(8)
        try {
            val futures = pool.invokeAll((1..2000).map { i ->
                Callable {
                    expression.evaluate(ExpressionContext(variables = mapOf("x" to i), data = mapOf("points" to i))).asInt()
                }
            }, 15, TimeUnit.SECONDS)
            futures.forEachIndexed { index, future -> assertEquals((index + 1) * 10001, future.get()) }
        } finally {
            pool.shutdownNow()
        }
    }
}
