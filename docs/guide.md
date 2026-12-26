# Подключение FunLibrary

Добавьте FunLibrary в depend своего plugin.yml и подключите её JAR для компиляции. Получите экземпляр через Bukkit PluginManager как su.funtime.library.FunLibrary.

Доступные сервисы — configs, scheduleManager, databaseManager, itemRegistry, expressionEngine и hooks.

| Интеграция | Возможности |
|---|---|
| hooks.funItems | Создание, определение и выдача кастомных предметов |
| hooks.funLoots | Список таблиц, генерация и выдача наград |
| hooks.funEco | Балансы, начисления, списания и переводы |

Интеграция может быть null, если соответствующий плагин выключен. Проверяйте isReady перед использованием FunItems и FunLoots. Их методы вызываются в основном потоке. Методы FunEco возвращают CompletableFuture, не блокируйте основной поток через get или join.

Сборка требует JDK 25 и Maven. Выполните `mvn clean verify -DfunItemsJar=/path/FunItems.jar -DfunLootsJar=/path/FunLoots.jar -DfunEcoJar=/path/FunEco.jar`. Готовый JAR находится в target. Зависимые плагины в JAR библиотеки не включаются.

Push в master запускает проверку и авторелиз по версии pom.xml с JAR и SHA-256. Для следующего релиза измените версию.
