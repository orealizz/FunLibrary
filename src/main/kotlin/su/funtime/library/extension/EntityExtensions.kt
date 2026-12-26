package su.funtime.library.extension

import org.bukkit.attribute.Attribute
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import su.funtime.library.game.entity.*
import su.funtime.library.pdc.PdcKey

fun <T : Entity> T.edit(block: EntityBuilder<T>.() -> Unit): T {
    entityThread()
    EntityBuilder<T>().apply(block).applyTo(this)
    return this
}

fun LivingEntity.attributeValue(attribute: Attribute): Double {
    entityThread()
    return requireNotNull(getAttribute(attribute)) { "Сущность $type не поддерживает $attribute" }.value
}

fun LivingEntity.healFully() { health = attributeValue(Attribute.MAX_HEALTH) }

fun LivingEntity.setHealthSafely(value: Double) {
    require(value.isFinite()) { "Здоровье должно быть конечным числом" }
    health = value.coerceIn(0.0, attributeValue(Attribute.MAX_HEALTH))
}

fun LivingEntity.clearEffects() {
    entityThread()
    activePotionEffects.forEach { removePotionEffect(it.type) }
}

fun LivingEntity.equip(block: EntityBuilder<LivingEntity>.Equipment.() -> Unit) = edit { equipment(block) }

fun Entity.distanceSquaredSafe(other: Entity): Double {
    entityThread()
    return if (world == other.world) location.distanceSquared(other.location) else Double.POSITIVE_INFINITY
}

fun Entity.nearbyEntities(radius: Double) = nearbyEntities<Entity>(radius, Entity::class.java)

inline fun <reified T : Entity> Entity.nearbyEntities(radius: Double, type: Class<T> = T::class.java): List<T> =
    nearbySelector(radius).type(type).find()

fun Entity.nearbySelector(radius: Double): EntitySelector<Entity> {
    entityThread()
    return EntitySelector.at(location).radius(radius).exclude(this)
}

fun Entity.hasTag(tag: String): Boolean {
    entityThread()
    return tag in scoreboardTags
}

fun Entity.removeTags(vararg tags: String) {
    entityThread()
    tags.forEach(::removeScoreboardTag)
}

fun <V : Any> Entity.hasData(key: PdcKey<V>, value: V): Boolean {
    entityThread()
    return pdc[key] == value
}
