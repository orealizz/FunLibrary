# Игровые сущности

Все операции с миром, реестром и сущностями выполняйте в основном потоке Paper. В примерах plugin имеет тип FunLibrary.

```kotlin
import org.bukkit.Material
import org.bukkit.entity.Zombie
import org.bukkit.potion.PotionEffectType
import su.funtime.library.extension.*
import su.funtime.library.game.entity.*
import su.funtime.library.expression.ExpressionContext
import kotlin.time.Duration.Companion.seconds

val boss = plugin.entityRegistry.register<Zombie>("king") {
    name("<dark_red>Король зомби")
    nameVisible(true)
    health(100.0)
    maxHealth(100.0)
    damage(15.0)
    removeWhenFarAway(false)
    equipment {
        mainHand(Material.NETHERITE_SWORD)
        mainHandDropChance(0f)
    }
    effects { add(PotionEffectType.SPEED, 60.seconds, 1) }
    pdc { set(EntityKeys.LEVEL, 10) }
    configure { setShouldBurnInDay(false) }
}

val king = boss.spawn(location) {
    maxHealth(200.0)
    health(200.0)
}

king.edit { glowing(true) }
val nearby: List<Zombie> = EntitySelector.at(location)
    .radius(20.0).type<Zombie>().alive().exclude(king)
    .pdc(EntityKeys.ID, "king").nearest(3).find()
```

Обычный spawn создаёт сущность в указанной точке загруженного чанка. Для поиска свободного места используйте spawnAround. Проверка учитывает границы, коллизии, опору, воду и ряд опасных блоков. Для нестандартных мобов и правил региона передайте своё условие. При ошибке синхронной группы уже созданные участники удаляются.

```kotlin
plugin.entitySpawner.spawnAround(boss, location, radius = 15.0, amount = 5, minRadius = 4.0) {
    it.block.lightLevel < 8
}

val task = plugin.entitySpawner.spawnBatched(boss, location, amount = 100, perTick = 5, delay = 20) { result ->
    result.onFailure { plugin.log.error("Ошибка спавна", it) }
}
```

Пакетный спавн работает одной задачей. При отмене задачи или ошибке ранее созданные сущности остаются. Для отложенного одиночного спавна задайте amount = 1.

## entities.yml

Файл в папке плагина загружается после items.yml. При изменении предметов перезагрузите сначала предметы, затем сущности. Неудачная загрузка сохраняет предыдущие шаблоны. Программные ID защищены от перезаписи из YAML.

```yaml
entities:
  guard:
    type: ZOMBIE
    name: "<red>Страж"
    name-visible: true
    health: 50
    attributes:
      max-health: 100
      attack-damage:
        expression: "10 + level * 2"
    settings:
      remove-when-far-away: false
    equipment:
      helmet:
        material: DIAMOND_HELMET
        drop-chance: 0.0
    effects:
      - type: SPEED
        duration: 60s
        amplifier: 1
    tags: [guard]
    pdc:
      level: {type: INTEGER, value: 5}
```

Вместо material можно указать item с ID зарегистрированного предмета. Выражения получают переменные из ExpressionContext. Значения PDC сами по себе не становятся переменными. Динамические значения проверяются при спавне.

```kotlin
plugin.entityRegistry.reload().getOrThrow()
val guard = plugin.entityRegistry.spawn("guard", location, ExpressionContext(variables = mapOf("level" to 5)))
val template = plugin.entityRegistry.getTemplate(guard)
```

Ключ funlibrary:entity-id записывается автоматически. Для сохранения после перезапуска сама сущность должна сохраняться сервером. persistent управляет сохранением, removeWhenFarAway управляет естественным исчезновением моба. Шаблон не хранит созданных сущностей. Не захватывайте живые сущности в долгоживущих лямбдах.

Селектор без радиуса и boundingBox ищет по всему выбранному миру. passive выбирает животных без цели, не реализующих Enemy. distanceSquaredSafe возвращает положительную бесконечность для разных миров. При редактировании уже существующей сущности изменения применяются последовательно, без отката.
