package su.funtime.library.command.impl

import su.funtime.library.FunLibrary
import su.funtime.library.extension.sendFormatted
import su.funtime.library.command.AbstractCommand

class PluginCommand(private val plugin: FunLibrary) : AbstractCommand("funlibrary", listOf("flib"), "Информация о FunLibrary") {
    override fun Branch.build() {
        executes { source.sendFormatted(plugin.mainConfig.value.messages.commandHelp) }
        literal("version") {
            executes { source.sendFormatted(plugin.mainConfig.value.messages.version, "version" to plugin.pluginMeta.version) }
        }
    }
}
