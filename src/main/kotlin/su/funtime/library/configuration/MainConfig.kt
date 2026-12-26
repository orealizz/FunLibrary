package su.funtime.library.configuration

import su.funtime.library.configuration.annotation.ConfigFile

@ConfigFile("config.yml")
class MainConfig : Configuration() {
    val messages = Messages()

    class Messages {
        var prefix = "<gold>FunTime <gray>»"
        var noPermission = "<prefix> <red>Недостаточно прав"
        var welcome = "<prefix> <green>Привет, <nick>!"
        var purchase = "<green>Ты купил <item> за <price>$"
        var commandHelp = "FunLibrary • /funlibrary version"
        var version = "FunLibrary <version>"
    }
}
