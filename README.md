# 🧰 FunLibrary

Общие инструменты для плагинов на Kotlin под Paper 26.3.

```kotlin
import su.funtime.library.extension.sendFormatted

player.sendFormatted("<gold>Монеты <white><amount>", "amount" to 500)
```

- 💬 [Текст и плейсхолдеры](docs/text.md) · [Выражения](docs/expressions.md)
- ⚙️ [Конфиги](docs/configuration.md) · [MySQL, SQLite и MongoDB](docs/database.md)
- 📦 [Предметы и PDC](docs/items.md) · [Сущности](docs/entity.md)

### Сборка

Нужны JDK 25 и Maven. Выполни `mvn clean package` и скопируй `target/FunLibrary-1.0-SNAPSHOT.jar` в папку `plugins`.
