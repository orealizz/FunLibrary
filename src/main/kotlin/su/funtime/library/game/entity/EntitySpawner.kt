package su.funtime.library.game.entity

import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.entity.*
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason
import org.bukkit.scheduler.BukkitTask
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.scheduler.ScheduleManager
import kotlin.math.*
import kotlin.random.Random

internal fun spawnClass(type: EntityType): Class<out Entity> {
    require(type.isSpawnable) { "Тип $type нельзя создать через Paper" }
    return requireNotNull(type.entityClass) { "Нет класса для $type" }
}

class EntitySpawner(private val scheduler: ScheduleManager? = null) {
    inline fun <reified T : Entity> spawn(location: Location, reason: SpawnReason = SpawnReason.CUSTOM,
                                          noinline block: EntityBuilder<T>.() -> Unit = {}) =
        spawn(T::class.java, location, reason, block)

    fun <T : Entity> spawn(type: Class<T>, location: Location, reason: SpawnReason = SpawnReason.CUSTOM,
                           block: EntityBuilder<T>.() -> Unit = {}): T {
        val world = ready(location)
        val builder = EntityBuilder<T>().apply(block)
        return insert(world, location, type, reason, builder::applyTo)
    }

    fun spawn(type: EntityType, location: Location, reason: SpawnReason = SpawnReason.CUSTOM,
              block: EntityBuilder<Entity>.() -> Unit = {}): Entity {
        val world = ready(location)
        val builder = EntityBuilder<Entity>().apply(block)
        return insert(world, location, spawnClass(type), reason, builder::applyTo)
    }

    private fun ready(location: Location): World {
        entityThread()
        location.checkFinite()
        require(location.isWorldLoaded) { "Мир спавна недоступен" }
        val world = requireNotNull(location.world) { "Мир не задан" }
        require(location.blockY in world.minHeight until world.maxHeight) { "Высота за пределами мира" }
        require(location.isChunkLoaded) { "Чанк спавна не загружен" }
        return world
    }

    private fun <T : Entity> insert(world: World, location: Location, type: Class<T>, reason: SpawnReason,
                                    setup: (T) -> Unit): T {
        val result = world.spawn(location, type, reason) { setup(it) }
        check(result.isValid) { "Спавн ${type.simpleName} отменён или завершился ошибкой" }
        return result
    }

    fun <T : Entity> spawn(template: EntityTemplate<T>, location: Location, reason: SpawnReason = SpawnReason.CUSTOM,
                           context: ExpressionContext = ExpressionContext(), block: EntityBuilder<T>.() -> Unit = {}): T =
        insert(ready(location), location, template.type, reason, template.prepare(context, block))

    fun <T : Entity> spawn(template: EntityTemplate<T>, location: Location, amount: Int,
                           reason: SpawnReason = SpawnReason.CUSTOM, context: ExpressionContext = ExpressionContext(),
                           block: EntityBuilder<T>.() -> Unit = {}): List<T> =
        group(amount) { spawn(template, location, reason, context, block) }

    private inline fun <T : Entity> group(amount: Int, create: () -> T): List<T> {
        require(amount > 0) { "Количество должно быть положительным" }
        val created = mutableListOf<T>()
        try {
            repeat(amount) { created += create() }
            return created
        } catch (error: Exception) {
            created.forEach { it.remove() }
            throw error
        }
    }

    fun <T : Entity> spawnAround(template: EntityTemplate<T>, center: Location, radius: Double, amount: Int,
                                 minRadius: Double = 0.0, attempts: Int = 32, verticalRange: Int = 4,
                                 reason: SpawnReason = SpawnReason.CUSTOM, context: ExpressionContext = ExpressionContext(),
                                 condition: (Location) -> Boolean = { true }): List<T> {
        val world = ready(center)
        require(radius.isFinite() && minRadius in 0.0..radius && radius <= 60000000) { "Неверные границы радиуса" }
        require(attempts in 1..1024 && verticalRange in 0..64) { "Неверный лимит поиска позиции" }
        return group(amount) {
            val setup = template.prepare(context) {}
            val entity = world.createEntity(center, template.type)
            setup(entity)
            val position = findPosition(entity, center, radius, minRadius, attempts, verticalRange, condition)
            check(entity.spawnAt(position, reason) && entity.isValid) { "Спавн ${template.id} отменён" }
            entity
        }
    }

    private fun findPosition(entity: Entity, center: Location, radius: Double, minRadius: Double,
                             attempts: Int, vertical: Int, condition: (Location) -> Boolean): Location {
        repeat(attempts) {
            val angle = Random.nextDouble() * 2 * PI
            val distance = sqrt(minRadius * minRadius + Random.nextDouble() * (radius * radius - minRadius * minRadius))
            val pos = center.clone().add(cos(angle) * distance, 0.0, sin(angle) * distance)
            if (!pos.isChunkLoaded) return@repeat
            for (step in 0..vertical * 2) {
                val offset = if (step % 2 == 0) -step / 2 else (step + 1) / 2
                pos.y = center.blockY.toDouble() + offset
                if (safe(entity, pos) && condition(pos.clone())) return pos
            }
        }
        error("За $attempts попыток не найдено безопасное место для ${entity.type}")
    }

    private fun safe(entity: Entity, pos: Location): Boolean {
        val world = pos.world ?: return false
        val box = entity.boundingBox.clone().shift(pos.toVector().subtract(entity.location.toVector()))
        if (box.minY <= world.minHeight || box.maxY > world.maxHeight || !world.worldBorder.isInside(pos)) return false
        for (x in floor(box.minX).toInt().shr(4)..floor(box.maxX).toInt().shr(4)) {
            for (z in floor(box.minZ).toInt().shr(4)..floor(box.maxZ).toInt().shr(4)) {
                if (!world.isChunkLoaded(x, z)) return false
            }
        }
        if (world.hasCollisionsIn(box) || world.getNearbyEntities(box).any { it is LivingEntity }) return false
        if (entity !is LivingEntity) return true
        val feet = pos.block
        if (entity is WaterMob) return feet.type == Material.WATER && world.getBlockAt(pos.blockX, floor(box.maxY - 0.001).toInt(), pos.blockZ).type == Material.WATER
        if (feet.isLiquid || feet.type in hazards) return false
        if (entity is Ghast || entity is Phantom || entity is Allay || entity is Vex || entity is Parrot || entity is Bat || entity is Bee || !entity.hasGravity()) return true
        val floor = feet.getRelative(0, -1, 0)
        return floor.type.isSolid && floor.type !in hazards && floor.boundingBox.maxY >= pos.y
    }

    fun <T : Entity> spawnBatched(template: EntityTemplate<T>, location: Location, amount: Int, perTick: Int = 10,
                                  delay: Long = 1, reason: SpawnReason = SpawnReason.CUSTOM,
                                  context: ExpressionContext = ExpressionContext(),
                                  onSpawn: (T) -> Unit = {}, onComplete: (Result<Int>) -> Unit = { it.getOrThrow() }): BukkitTask {
        entityThread()
        require(amount > 0 && perTick > 0 && delay >= 0) { "Неверные параметры пакетного спавна" }
        val schedule = requireNotNull(scheduler) { "Передайте ScheduleManager для пакетного спавна" }
        val origin = location.clone()
        val snapshot = context.snapshot()
        var done = 0
        lateinit var task: BukkitTask
        task = schedule.timer(delay, 1) {
            try {
                repeat(minOf(perTick, amount - done)) {
                    if (task.isCancelled) return@timer
                    onSpawn(spawn(template, origin, reason, snapshot))
                    done++
                }
            } catch (error: Exception) {
                task.cancel()
                onComplete(Result.failure(error))
                return@timer
            }
            if (done == amount) {
                task.cancel()
                onComplete(Result.success(done))
            }
        }
        return task
    }

    private companion object {
        val hazards by lazy { setOf(Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.FIRE, Material.SOUL_FIRE, Material.POWDER_SNOW, Material.SWEET_BERRY_BUSH) }
    }
}
