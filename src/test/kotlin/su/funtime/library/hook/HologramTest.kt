package su.funtime.library.hook

import org.bukkit.Location
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import su.funtime.library.hook.impl.hologram.ManagedHolograms

class HologramTest {
    private val objects = mutableMapOf<String, Any>()
    private val location = Location(null, 0.0, 0.0, 0.0)
    private val hook = object : ManagedHolograms<Any>() {
        override fun find(id: String) = objects[id]
        override fun spawn(id: String, location: Location, lines: List<String>) = Any().also { objects[id] = it }
        override fun relocate(hologram: Any, location: Location) = Unit
        override fun edit(hologram: Any, lines: List<String>) = Unit
        override fun delete(id: String, hologram: Any) {
            objects.remove(id)
        }
    }

    @Test fun editsAndCopiesLines() {
        assertTrue(hook.create("a", location, listOf("A")))
        assertTrue(hook.addLine("a", "C"))
        assertTrue(hook.insertLine("a", 1, "B"))
        assertFalse(hook.setLine("a", -1, "X"))
        assertTrue(hook.copy("a", "b", location))
        assertTrue(hook.removeLine("a", 1))
        assertEquals(listOf("A", "B", "C"), hook.getLines("b"))
        assertTrue(hook.move("a", location.clone().add(2.0, 0.0, 0.0)))
        assertEquals(2.0, hook.getLocation("a")?.x)
        assertEquals(0.0, hook.getLocation("b")?.x)
        hook.clear()
        assertTrue(hook.ids.isEmpty())
    }

    @Test fun preservesReplacedHologram() {
        assertTrue(hook.create("test", location, listOf("A")))
        val other = Any()
        objects["test"] = other
        assertFalse(hook.update("test", listOf("B")))
        hook.close()
        assertSame(other, objects["test"])
    }

    @Test fun closesOnlyOwnedHolograms() {
        objects["external"] = Any()
        assertFalse(hook.create("external", location, listOf("A")))
        assertTrue(hook.create("own", location, listOf("B")))
        hook.close()
        hook.close()
        assertEquals(setOf("external"), objects.keys)
    }
}
