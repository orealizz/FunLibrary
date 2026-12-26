package su.funtime.library.command

import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.builder.ArgumentBuilder
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.builder.RequiredArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.suggestion.SuggestionProvider
import org.bukkit.command.CommandSender

abstract class AbstractCommand(
    val name: String,
    val aliases: List<String> = emptyList(),
    val description: String = ""
) {
    init {
        val labels = listOf(name) + aliases
        require(labels.all { it.matches(Regex("[a-z0-9_-]+")) }) { "Недопустимое имя команды или алиаса: $labels" }
        require(labels.distinct().size == labels.size) { "Имена команд и алиасов должны быть уникальны" }
    }

    abstract fun Branch.build()

    internal fun root(): LiteralArgumentBuilder<CommandSender> {
        val root = LiteralArgumentBuilder.literal<CommandSender>(name)
        Branch(root).build()
        return root
    }

    @DslMarker
    annotation class CommandDsl

    @CommandDsl
    class Branch internal constructor(private val node: ArgumentBuilder<CommandSender, *>) {
        fun literal(name: String, block: Branch.() -> Unit) {
            val child = LiteralArgumentBuilder.literal<CommandSender>(name)
            Branch(child).block()
            node.then(child)
        }

        fun <T> argument(
            name: String,
            type: ArgumentType<T>,
            suggestions: (CommandContext<CommandSender>.() -> Iterable<String>)? = null,
            block: Branch.() -> Unit
        ) {
            val child = RequiredArgumentBuilder.argument<CommandSender, T>(name, type)
            if (suggestions != null) child.suggests(SuggestionProvider { context, builder ->
                suggestions(context).filter { it.startsWith(builder.remaining, true) }
                    .forEach { builder.suggest(it) }
                builder.buildFuture()
            })
            Branch(child).block()
            node.then(child)
        }

        fun requires(condition: (CommandSender) -> Boolean) {
            val previous = node.requirement
            node.requires { previous.test(it) && condition(it) }
        }

        fun permission(value: String) = requires { it.hasPermission(value) }

        fun executes(action: CommandContext<CommandSender>.() -> Unit) {
            node.executes {
                action(it)
                1
            }
        }
    }
}
