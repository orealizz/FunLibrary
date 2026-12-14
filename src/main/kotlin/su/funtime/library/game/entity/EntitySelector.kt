package su.funtime.library.game.entity

import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.*
import org.bukkit.util.BoundingBox
import su.funtime.library.extension.pdc
import su.funtime.library.pdc.PdcKey
import su.funtime.library.text.TextFormatter

class EntitySelector<T : Entity> private constructor(
    private val center: Location,
    private val kind: Class<T>,
    private val accepts: (Entity) -> Boolean = { true },
    private val range: Double? = null,
    private val bounds: BoundingBox? = null,
    private val order: Order = Order.NONE,
    private val maximum: Int = Int.MAX_VALUE
) {
    private enum class Order { NONE, NEAREST, FARTHEST, RANDOM }

    companion object {
        fun at(location: Location): EntitySelector<Entity> {
            entityThread()
            location.checkFinite()
            return EntitySelector(location.clone(), Entity::class.java)
        }
    }

    private fun copy(origin: Location = center, radius: Double? = range, box: BoundingBox? = bounds,
                     sort: Order = order, count: Int = maximum, test: (Entity) -> Boolean = accepts): EntitySelector<T> {
        require(count >= 0) { "Лимит не может быть отрицательным" }
        return EntitySelector(origin, kind, test, radius, box, sort, count)
    }

    fun world(world: World) = copy(origin = center.clone().apply { this.world = world })
    fun radius(value: Double): EntitySelector<T> {
        require(value.isFinite() && value > 0) { "Радиус должен быть положительным и конечным" }
        return copy(radius = value)
    }
    fun boundingBox(box: BoundingBox) = copy(box = box.clone())
    fun <R : Entity> type(clazz: Class<R>) =
        EntitySelector(center, clazz, { e -> kind.isInstance(e) && accepts(e) }, range, bounds, order, maximum)
    inline fun <reified R : Entity> type() = type(R::class.java)
    fun type(type: EntityType) = filter { it.type == type }
    fun filter(predicate: (T) -> Boolean) = copy(test = { accepts(it) && predicate(kind.cast(it)) })
    fun living() = type<LivingEntity>()
    fun players() = type<Player>()
    fun hostile() = type<Enemy>()
    fun passive() = type<Animals>().filter { it !is Enemy && it.target == null }
    fun valid() = filter { it.isValid }
    fun alive() = filter { it.isValid && !it.isDead }
    fun health(range: ClosedFloatingPointRange<Double>) = filter { it is LivingEntity && it.health in range }
    fun tag(value: String) = filter { value in it.scoreboardTags }
    fun pdc(key: PdcKey<*>) = filter { it.pdc.has(key) }
    fun <V : Any> pdc(key: PdcKey<V>, value: V) = filter { it.pdc[key] == value }
    fun name(value: Component) = filter { it.customName() == value }
    fun name(value: String) = name(TextFormatter.miniMessage(value))
    fun exclude(vararg entities: Entity) = filter { it !in entities }
    fun visibleFrom(observer: LivingEntity) = filter { observer.world == it.world && observer.hasLineOfSight(it) }
    fun nearest(count: Int = 1) = copy(sort = Order.NEAREST, count = count)
    fun farthest(count: Int = 1) = copy(sort = Order.FARTHEST, count = count)
    fun random(count: Int = 1) = copy(sort = Order.RANDOM, count = count)
    fun limit(count: Int) = copy(count = count)

    private fun candidates(): Sequence<T> {
        entityThread()
        if (maximum == 0) return emptySequence()
        val world = requireNotNull(center.world) { "Мир поиска недоступен" }
        val radius = range
        val box = radius?.let { BoundingBox.of(center, it, it, it) } ?: bounds
        val source = if (box == null) world.getEntitiesByClass(kind) else world.getNearbyEntities(box)
        return source.asSequence().filterIsInstance(kind).filter {
            (radius == null || distance(it) <= radius * radius) &&
                (bounds == null || bounds.overlaps(it.boundingBox)) && accepts(it)
        }
    }

    private fun distance(entity: T) = entity.location.distanceSquared(center)
    fun exists() = candidates().any()
    fun count() = candidates().take(maximum).count()
    fun findFirst(): T? = when (order) {
        Order.NONE -> candidates().firstOrNull()
        Order.NEAREST -> candidates().minByOrNull(::distance)
        Order.FARTHEST -> candidates().maxByOrNull(::distance)
        Order.RANDOM -> candidates().toList().randomOrNull()
    }

    fun find(): List<T> {
        if (maximum == 1) return listOfNotNull(findFirst())
        val source = candidates()
        return when (order) {
            Order.NONE -> source.take(maximum).toList()
            Order.RANDOM -> source.toList().shuffled().take(maximum)
            else -> {
                val ranked = source.map { it to distance(it) }.toMutableList()
                if (order == Order.NEAREST) ranked.sortBy { it.second } else ranked.sortByDescending { it.second }
                ranked.asSequence().take(maximum).map { it.first }.toList()
            }
        }
    }
}
