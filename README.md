# 🧰 FunLibrary

Общие инструменты для плагинов на Kotlin под Paper 26.3.

- 💬 [Текст и плейсхолдеры](docs/text.md) · [Выражения](docs/expressions.md)
- ⚙️ [Конфиги](docs/configuration.md) · [MySQL, SQLite и MongoDB](docs/database.md)
- 📦 [Предметы и PDC](docs/items.md) · [Сущности](docs/entity.md)

### Сборка

Нужны JDK 25 и Maven. Выполни `mvn clean package` и скопируй `target/FunLibrary-1.0.jar` в папку `plugins`.

[Скачать последнюю версию](https://github.com/orealizz/FunLibrary/releases/latest) · При смене версии в `pom.xml` GitHub Actions публикует JAR после прохождения тестов. Версии `-SNAPSHOT` пропускаются.
