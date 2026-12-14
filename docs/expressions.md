# Выражения FunLibrary

`plugin.expressionEngine` доступен из FunLibrary. Для собственного набора функций создай отдельный `ExpressionEngine(cacheSize = 256)`. Размер задаёт максимум разобранных выражений в LRU-кеше.

```kotlin
val engine = plugin.expressionEngine
val damage = engine.compile("base_damage * (1 + level * 0.15)")
val amount = damage.evaluate("base_damage" to 10.0, "level" to 5).asDouble()
val allowed = engine.evaluate(
    "level >= 10 && balance >= 500",
    "level" to 15,
    "balance" to 1000
).asBoolean()
```

Методы результата — `asInt()`, `asLong()`, `asDouble()`, `asDecimal()`, `asBoolean()`, `asString()`. Преобразование в целое требует целого числа в диапазоне выбранного типа. Ошибки разбора, выполнения и преобразования приводят к `ExpressionException` с сохранением причины.

## Переменные

```kotlin
engine.variables.constant("base_damage", 10)
engine.variables.register("multiplier") { it.data.getValue("factor") }
engine.variables.registerPlayer("player_level") { level }

val context = ExpressionContext(player = player, data = mapOf("factor" to 1.5))
val damage = engine.evaluate("base_damage * multiplier + player_level", context).asDouble()
```

Имена переменных не зависят от регистра. Явные значения в контексте имеют приоритет. Провайдер вызывается при первом обращении и только один раз за вычисление. Для каждого вызова фиксируется свой набор провайдеров. Изменения через `register`, `constant`, `unregister` и `clear` действуют со следующего вычисления без повторной компиляции. Для доступа к игроку используй `registerPlayer` в основном потоке.

## Функции

```kotlin
engine.functions.register("double", 1) { _, args ->
    args[0].asDecimal() * 2.toBigDecimal()
}

engine.functions.register("reward", ExpressionValue.Type.NUMBER) { context, args ->
    val multiplier = context.data.getValue("multiplier") as Double
    args.single().asDouble() * multiplier
}

val context = ExpressionContext(
    player = player,
    variables = mapOf("base" to 10),
    data = mapOf("multiplier" to 1.5)
)
val reward = engine.evaluate("reward(base) + health()", context).asDouble()
```

Типы аргументов — `NUMBER`, `STRING`, `BOOLEAN`. Регистрация по количеству разрешает любые типы до обращения к типизированному методу. Повторная регистрация заменяет пользовательскую функцию. Встроенные имена зарезервированы. `engine.functions.unregister("double")` удаляет функцию. Изменения сбрасывают кеш и действуют и на уже выданные выражения при следующем вычислении.

- `clamp(value, min, max)`, `lerp(start, end, progress)`, стандартный `round(value, precision)`.
- `random()` возвращает значение от нуля до единицы без верхней границы. У `random(min, max)` верхняя граница исключена, при равных границах возвращается это число. У `random_int(min, max)` обе границы включены. `chance(percent)` принимает от 0 до 100.
- `health()`, `max_health()`, `level()`, `food()`, `online()`, `permission("fun.vip")`, `has_item("DIAMOND", 2)` требуют игрока в контексте и вызова в основном потоке сервера.
- `placeholder("player_name")` требует включённого PlaceholderAPI и возвращает строку. Числовой результат можно разобрать функцией `NUMBER_PARSE`.

## Проверка и потоки

```kotlin
engine.validate(formula).onFailure { plugin.log.error("Ошибка формулы", it) }
```

`validate` проверяет синтаксис, имена функций и количество аргументов без выполнения. Значения переменных, типы аргументов, наличие игрока и деление на ноль проверяются при вычислении. `engine.clearCache()` очищает кеш вручную.

При каждом вызове движок копирует шаблон EvalEx с отдельным хранилищем переменных. Карты контекста копируются поверхностно. Для параллельных вызовов передавай неизменяемые дополнительные данные и используй потокобезопасные обработчики. Игровые функции не переключают поток. Чтобы вычислять формулу в фоне, заранее считай значения Bukkit в основном потоке и передай их как переменные.
