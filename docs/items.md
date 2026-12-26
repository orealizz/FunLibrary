# Предметы и PDC

Работай с Bukkit-объектами в основном потоке сервера. Для Leaf требуется совместимая с проектом версия Paper API. Обёртки не переключают поток.

## Создание и редактирование

```kotlin
import org.bukkit.Material
import org.bukkit.enchantments.Enchantment
import org.bukkit.inventory.ItemFlag
import su.funtime.library.game.item.*
import su.funtime.library.extension.*
import su.funtime.library.pdc.*
import su.funtime.library.text.TextFormat
import java.util.UUID

val sword = item(Material.NETHERITE_SWORD) {
    name("<red>Меч разрушения")
    itemName("Меч")
    lore("<gray>Легендарный предмет", "", "<white>Урон: <red>25")
    unbreakable()
    enchantment(Enchantment.SHARPNESS, 5)
    flags(ItemFlag.HIDE_ENCHANTS)
    pdc {
        this[ItemKeys.FTID] = "destruction_sword"
        this[ItemKeys.DONITEM] = true
    }
}

sword.edit {
    name("&6Улучшенный меч", TextFormat.LEGACY)
    enchantment(Enchantment.SHARPNESS, 7)
}

val copy = sword.copy(amount = 1) { glint(true) }
val restored = ItemFactory.create(copy.serializeAsBytes())
```

`edit` меняет исходный предмет. `ItemFactory.create(source)` и `copy` создают копию. Для смены материала используй `ItemFactory.create(source, material)`. Допустимый размер конкретного стака учитывай отдельно от диапазона количества 1–99.

Внутри DSL изменения метаданных выполняются пакетом. Перед `data`, `unsetData`, `resetData` накопленные изменения применяются. Не меняй исходный предмет отдельно внутри обработчика метаданных. Редактирование не транзакционное. Для изоляции работай с копией.

```kotlin
val box = item(Material.SHULKER_BOX) {
    contents(sword, null, item(Material.DIAMOND) { amount(4) })
}

val potion = item(Material.POTION) {
    meta<org.bukkit.inventory.meta.PotionMeta> {
        color = org.bukkit.Color.AQUA
    }
}
```

Для специализированных предметов доступны `headTexture` с Base64-свойством textures, `potion`, `book`, `banner`, `leatherColor`, `bundle` и `contents`. Метод `damage` задаёт износ, `durability` — оставшуюся прочность, `maxDamage` — максимум.

## Ключи и идентификация

```kotlin
data class Stats(val damage: Double, val defense: Int)

val statsKey = pdcKey("funitems", "stats", PdcType.json<Stats> {
    require(it.damage.isFinite() && it.defense >= 0) { "Некорректные характеристики" }
})
val owners = pdcKey("funitems", "owners", PdcType.list<UUID>())
val levelKey = pdcKey<Int>("funitems", "level")
val extra = pdcKey("funitems", "extra", PdcType.container)
val cooldown = pdcKey<java.time.Duration>("funitems", "cooldown")

sword.editPdc {
    this[statsKey] = Stats(25.0, 10)
    this[owners] = listOf(player.uniqueId)
    this[cooldown] = java.time.Duration.ofMinutes(5)
    nested(extra) { this[levelKey] = 3 }
}

val id = sword.instanceId()
val level = player.pdc.getOrDefault(levelKey, 1)
```

`typeId` соответствует ключу `minecraft:ftid`. `instanceIdOrNull` только читает `funitems:uuid`. Первый вызов `instanceId()` записывает UUID, следующие возвращают прежний. Он сохраняется вместе с PDC предмета. Клон и весь стак имеют тот же UUID. Это не защита от дюпов. Если копия должна иметь новый UUID, явно присвой `copy.pdc[pdcKey<UUID>("funitems", "uuid")] = UUID.randomUUID()`.

UUID хранится в 16 байтах, старшие 64 бита идут первыми. Enum хранится по имени. Duration — неотрицательная строка ISO-8601 с точностью до наносекунд, например `PT5M`. JSON использует Gson из Paper. Для обязательных полей и диапазонов задай проверку после десериализации. Свой адаптер можно передать прямо в `pdcKey` или зарегистрировать через `PdcType.register(adapter)` перед созданием ключей. Для списков указывай конкретный адаптер элементов.

Для отсутствующего ключа чтение возвращает null. Несовместимый примитив или ошибка декодирования вызывают исключение. `has` проверяет нативный тип хранения, поэтому байтовый массив неподходящей длины обнаруживается при чтении UUID. Составные операции `getOrPut`, `consume`, `copyTo` не атомарны.

`editPdc` применяет пакет один раз. Не сохраняй контейнер, переданный в блок. Для размещённого TileState применяется `update(false, false)`. Для ItemMeta и снимка блока вне мира результат нужно установить владельцу. `clear("funitems")` ограничивает очистку указанным пространством имён. `clearAll()` удаляет и чужие ключи.

## Шаблоны

Помести файл в `plugins/FunLibrary/items.yml`. При включении плагина он читается автоматически, если существует.

```yaml
destruction-sword:
  material: NETHERITE_SWORD
  amount: 1
  name: "<red>Меч разрушения"
  lore:
    - "<gray>Владелец: <owner>"
    - "<white>Урон: <damage>"
  damage:
    expression: "10 + level * 2.5"
  unbreakable: true
  enchantments:
    sharpness: 5
  pdc:
    minecraft:ftid:
      type: string
      value: destruction_sword
    minecraft:don-item:
      type: boolean
      value: true
    funitems:damage:
      type: double
      expression: damage
```

```kotlin
val registry = plugin.itemRegistry
registry.reload().onFailure { plugin.log.error("Ошибка загрузки предметов", it) }
val sword = registry.create("destruction-sword", "level" to 6, "owner" to player.name)
val template = ItemTemplate.from(sword)
registry.register("special", template)
val independent = registry.create("special")
```

Формулы компилируются при загрузке. Числовые поля с `expression` вычисляются в порядке объявления и доступны в MiniMessage и последующих выражениях. Текст подставляется без разбора пользовательской разметки. Контекст игрока передаётся через `registry.create(id, ExpressionContext(player = player, variables = args))`.

Выражения поддерживаются в количестве, уровне зачарований, флаге unbreakable и значениях PDC. В YAML доступны string, boolean, byte, short, int, long, float, double, uuid и duration. Для других типов используй Kotlin DSL. Строки с формулами без `expression` остаются текстом. Ошибка чтения, проверки структуры или компиляции сохраняет прежний набор шаблонов. Значения переменных и результаты динамических выражений проверяются при создании экземпляра. Ручная регистрация имеет приоритет над YAML и сохраняется при перезагрузке.

## Поиск

```kotlin
val swords = itemMatcher {
    material(Material.NETHERITE_SWORD)
    pdc(ItemKeys.FTID, "destruction_sword")
    enchantment(Enchantment.SHARPNESS, minLevel = 5)
}

val damaged = itemMatcher { damage(1..Int.MAX_VALUE) }
val slots = (swords and !damaged).slots(player.inventory)
val found = swords.findAll(player.inventory)
```

Условия одного блока объединяются через AND. Для составных проверок доступны `and`, `or`, `!` и `where { ... }`. Пустые слоты не совпадают даже с отрицанием.
