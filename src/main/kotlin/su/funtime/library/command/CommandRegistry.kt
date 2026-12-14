package su.funtime.library.command

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.exceptions.CommandSyntaxException
import org.bukkit.command.Command
import su.funtime.library.FunLibrary
import su.funtime.library.extension.sendFormatted
import org.bukkit.command.CommandSender
import org.bukkit.command.PluginIdentifiableCommand
import org.bukkit.plugin.java.JavaPlugin

class CommandRegistry(
    private val owner: JavaPlugin,
    command: AbstractCommand
) : Command(command.name, command.description, "/" + command.name, command.aliases.toMutableList()), PluginIdentifiableCommand {
    override fun getPlugin(): JavaPlugin = owner

    private val dispatcher = CommandDispatcher<CommandSender>()
    private val root = dispatcher.register(command.root())

    private fun input(args: Array<out String>) =
        if (args.isEmpty()) root.name else root.name + " " + args.joinToString(" ")

    override fun execute(sender: CommandSender, label: String, args: Array<out String>): Boolean {
        if (!owner.isEnabled) return false
        if (!root.canUse(sender)) {
            sender.sendFormatted((owner as? FunLibrary)?.mainConfig?.value?.messages?.noPermission ?: "Недостаточно прав")
            return true
        }
        try {
            dispatcher.execute(input(args), sender)
        } catch (error: CommandSyntaxException) {
            sender.sendMessage("Ошибка команды: " + error.message)
        }
        return true
    }

    override fun tabComplete(sender: CommandSender, alias: String, args: Array<out String>): List<String> {
        if (!owner.isEnabled || !root.canUse(sender)) return emptyList()
        val line = input(args)
        val parsed = dispatcher.parse(line, sender)
        val parent = parsed.context.findSuggestionContext(line.length).parent
        val start = line.lastIndexOf(' ') + 1
        return dispatcher.getCompletionSuggestions(parsed).getNow(null)?.list.orEmpty()
            .filter { parent.getChild(it.text)?.canUse(sender) != false }
            .map { it.apply(line).drop(start) }
    }
}
