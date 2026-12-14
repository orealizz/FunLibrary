package su.funtime.library.game.entity

import org.bukkit.Location
import org.bukkit.entity.Entity
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.extension.pdc
import su.funtime.library.pdc.pdcKey
import su.funtime.library.validation.Validator
import su.funtime.library.validation.rule.impl.matches

object EntityKeys {
    val ID = pdcKey<String>("funlibrary", "entity-id")
    val LEVEL = pdcKey<Int>("funlibrary", "level")
}

class EntityTemplate<T : Entity> internal constructor(
    val id: String,
    val type: Class<T>,
    private val settings: EntityBuilder<T>.(ExpressionContext) -> Unit
) {
    init { identifier.validateOrThrow(id) }

    internal fun prepare(context: ExpressionContext, block: EntityBuilder<T>.() -> Unit): (T) -> Unit {
        val builder = EntityBuilder<T>().apply {
            settings(context)
            block()
        }
        return { entity ->
            builder.applyTo(entity)
            entity.pdc[EntityKeys.ID] = id
        }
    }

    fun spawn(location: Location, context: ExpressionContext = ExpressionContext(), block: EntityBuilder<T>.() -> Unit = {}) =
        EntitySpawner().spawn(this, location, context = context, block = block)

    companion object {
        private val identifier = Validator<String> { matches(Regex("[a-z0-9._-]+"), "Недопустимый ID сущности") }

        inline fun <reified T : Entity> create(id: String, noinline block: EntityBuilder<T>.() -> Unit = {}) =
            create(id, T::class.java, block)

        fun <T : Entity> create(id: String, type: Class<T>, block: EntityBuilder<T>.() -> Unit = {}) =
            EntityTemplate(id, type) { block() }
    }
}
