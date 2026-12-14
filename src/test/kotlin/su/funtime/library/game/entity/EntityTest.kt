package su.funtime.library.game.entity

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.entity.Entity
import org.bukkit.entity.Zombie
import org.bukkit.entity.ArmorStand
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.util.BoundingBox
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito.*
import su.funtime.library.expression.ExpressionContext
import su.funtime.library.expression.ExpressionEngine
import su.funtime.library.game.item.ItemRegistry
import java.nio.file.Files
import java.nio.file.Path

class EntityTest {
    private val engine = ExpressionEngine()
    private val registry = EntityRegistry(engine, ItemRegistry(engine))

    @Test fun registration() {
        assertThrows(IllegalArgumentException::class.java) { registry.register<Zombie>("bad id") {} }
        val original = registry.register<Zombie>("boss") {}
        assertThrows(IllegalArgumentException::class.java) { registry.register<Zombie>("boss") {} }
        assertSame(original, registry["boss"])
        val replacement = registry.register<Zombie>("boss", replace = true) {}
        assertSame(replacement, registry["boss"])
        assertTrue(registry.unregister("boss"))
        assertNull(registry.getOrNull("boss"))
    }

    @Test fun invalidSettings() {
        val builder = EntityBuilder<Zombie>()
        assertThrows(IllegalArgumentException::class.java) { builder.health(Double.NaN) }
        assertThrows(IllegalArgumentException::class.java) { builder.equipment { helmetDropChance(1.1f) } }
        assertThrows(IllegalArgumentException::class.java) {
            EntityBuilder<ArmorStand>().apply { ai(true) }.applyTo(mock(ArmorStand::class.java))
        }
    }

    @Test fun independentOverrides() {
        val template = EntityTemplate.create<Zombie>("boss") { glowing(true) }
        fun zombie(): Zombie {
            val result = mock(Zombie::class.java)
            val pdc = mock(PersistentDataContainer::class.java)
            `when`(result.persistentDataContainer).thenReturn(pdc)
            return result
        }
        val first = zombie()
        val second = zombie()
        template.prepare(ExpressionContext()) { glowing(false) }(first)
        template.prepare(ExpressionContext()) {}(second)
        verify(first).isGlowing = false
        verify(second).isGlowing = true
        verify(second, never()).isGlowing = false
        verify(first.persistentDataContainer).set(EntityKeys.ID.key, EntityKeys.ID.type, "boss")
    }

    @Test fun spatialFilter() {
        mockStatic(Bukkit::class.java).use { server ->
            server.`when`<Boolean> { Bukkit.isPrimaryThread() }.thenReturn(true)
            val world = mock(World::class.java)
            val center = Location(world, 0.0, 0.0, 0.0)
            fun zombie(x: Double): Zombie {
                val entity = mock(Zombie::class.java)
                `when`(entity.location).thenReturn(Location(world, x, 0.0, 0.0))
                return entity
            }
            val near = zombie(1.0)
            val far = zombie(4.0)
            val all = listOf<Entity>(far, zombie(8.0), near, mock(ArmorStand::class.java))
            `when`(world.getNearbyEntities(any(BoundingBox::class.java))).thenReturn(all)
            val query = EntitySelector.at(center).radius(5.0).type<Zombie>()
            val sorted: List<Zombie> = query.nearest(2).find()
            assertEquals(listOf(near, far), sorted)
            assertSame(far, query.farthest().findFirst())
            assertEquals(1, query.exclude(near).count())
            assertTrue(query.exists())
            assertThrows(IllegalArgumentException::class.java) { query.radius(-1.0) }
        }
    }

    @Test fun failedReload(@TempDir dir: Path) {
        mockStatic(Bukkit::class.java).use { server ->
            server.`when`<Boolean> { Bukkit.isPrimaryThread() }.thenReturn(true)
            val file = dir.resolve("entities.yml")
            Files.writeString(file, "entities: {label: {type: TEXT_DISPLAY, settings: {glowing: true}}}")
            registry.reload(file).getOrThrow()
            val label = registry["label"]
            Files.writeString(file, "entities: {label: {type: TEXT_DISPLAY, settings: {ai: true}}}")
            assertTrue(registry.reload(file).isFailure)
            assertSame(label, registry["label"])
            val original = registry.register<Zombie>("boss") {}
            Files.writeString(file, "entities: {boss: {type: ZOMBIE}}")
            assertTrue(registry.reload(file).isFailure)
            assertSame(original, registry["boss"])
        }
    }
}
