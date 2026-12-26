# Текст и плейсхолдеры

Расширения текста, предметов и PDC находятся в `su.funtime.library.extension`. Для правил валидации сохранены существующие импорты.

```kotlin
import su.funtime.library.extension.*
import su.funtime.library.text.*
import su.funtime.library.text.placeholder.*

val messages = plugin.mainConfig.value.messages
player.sendFormatted(messages.welcome)
player.sendFormatted(messages.purchase, "item" to item.effectiveName(), "price" to 5000)
player.sendActionBarFormatted(messages.balance)
player.sendTitleFormatted("<gold>Победа!", "Награда <reward>", "reward" to 1000)
```

При первом включении FunLibrary создаёт `config.yml` через ConfigurationManager. После изменения файла используй `plugin.mainConfig.reload()` и получи новую версию через `value`. Старые языковые файлы не читаются. Перенеси собственные изменения вручную. Поля корзины выбираются кодом вызывающего плагина.

Пример замены сообщений в обычном конфиге на английские.

```yaml
messages:
  no-permission: "<prefix> <red>Access denied"
  welcome: "<prefix> <green>Welcome, <nick>!"
  purchase: "<green>You bought <item> for $<price>"
  insufficient: "<red>Insufficient funds"
  balance: "<prefix> <white>Balance: %vault_eco_balance%"
  cart-one: "<gold>Your cart contains <count> item"
  cart-other: "<gold>Your cart contains <count> items"
```

## Регистрация

```kotlin
PlaceholderRegistry.register("discount", owner = plugin) { context ->
    context.data["discount"] ?: 0
}
PlaceholderRegistry.registerPlayer("ping", owner = plugin) { it.ping }
val context = PlaceholderContext(
    player = player,
    values = mapOf("item" to "Алмаз"),
    placeholders = mapOf("price" to { 5000 }),
    data = mapOf("discount" to 15)
)
val message = TextFormatter.miniMessage("<prefix> <item> <price> <discount>%", context)
```

Для стороннего плагина передавай `owner`, чтобы его обработчики удалились при отключении. Регистрации без владельца живут до ручного удаления или отключения FunLibrary. Имена стандартных тегов MiniMessage зарезервированы. Локальные аргументы имеют приоритет над контекстными функциями, затем используется реестр. Для динамического значения один раз за вызов передай лямбду. Результаты не переносятся между вызовами.

Строки подставляются буквально. Для доверенной разметки передавай `TextFormatter.trusted("<gold>VIP")` или готовый компонент. Для плоского текста без разбора тегов используй `PlaceholderParser.parse`. JSON разбирается до подстановки. Legacy и Plain не сохраняют все события и стили Adventure.

Вызовы с игроком, Bukkit и PlaceholderAPI выполняй в основном потоке. Если расширение доверенное, можно явно установить `papiFormat = TextFormat.LEGACY` или `TextFormat.MINI_MESSAGE` в контексте. По умолчанию результат PAPI вставляется обычным текстом.

```kotlin
val button = TextComponentBuilder.build {
    append("FunTime") {
        color("#FF5500")
        bold()
    }
    append(" » Открыть меню") {
        hover("<yellow>Нажми сюда")
        runCommand("/menu")
    }
    newLine()
    miniMessage("<green>Добро пожаловать!")
}
```
