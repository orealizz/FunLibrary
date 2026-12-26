package su.funtime.library.pdc

import org.bukkit.NamespacedKey
import org.bukkit.block.TileState
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import su.funtime.library.extension.ItemKeys
import su.funtime.library.extension.typeId
import su.funtime.library.extension.instanceId
import su.funtime.library.game.item.itemMatcher
import su.funtime.library.extension.editPdc
import su.funtime.library.extension.pdc
import su.funtime.library.pdc.type.PdcType
import su.funtime.library.pdc.type.impl.DurationType
import su.funtime.library.pdc.type.impl.EnumType
import su.funtime.library.pdc.type.impl.UUIDType
import java.time.Duration
import java.util.UUID
import java.util.function.Consumer

class PdcTest {
    private val context = Mockito.mock(PersistentDataAdapterContext::class.java)
    private enum class Rank { USER, ADMIN }
    private data class Stats(val damage: Double, val defense: Int)

    @Test fun primitiveRepresentations() {
        val uuid = UUID.randomUUID()
        val bytes = UUIDType.toPrimitive(uuid, context)
        assertEquals(16, bytes.size)
        assertEquals(uuid, UUIDType.fromPrimitive(bytes, context))
        assertThrows(IllegalArgumentException::class.java) { UUIDType.fromPrimitive(ByteArray(5), context) }
        val rank = EnumType(Rank::class.java)
        assertEquals("ADMIN", rank.toPrimitive(Rank.ADMIN, context))
        assertEquals(Rank.ADMIN, rank.fromPrimitive("ADMIN", context))
        assertThrows(IllegalArgumentException::class.java) { rank.fromPrimitive("UNKNOWN", context) }
        val duration = Duration.ofSeconds(13, 420)
        assertEquals(duration, DurationType.fromPrimitive(DurationType.toPrimitive(duration, context), context))
        assertThrows(IllegalArgumentException::class.java) { DurationType.fromPrimitive("-PT1S", context) }
        assertThrows(IllegalArgumentException::class.java) { DurationType.fromPrimitive("oops", context) }
    }

    @Test fun jsonAndKeys() {
        val json = PdcType.json<Stats>()
        val stats = Stats(25.0, 10)
        assertEquals(stats, json.fromPrimitive(json.toPrimitive(stats, context), context))
        assertThrows(IllegalArgumentException::class.java) { json.fromPrimitive("{bad", context) }
        assertThrows(IllegalArgumentException::class.java) { json.fromPrimitive("null", context) }
        val generic = PdcType.json<List<Stats>>()
        assertEquals(stats, generic.fromPrimitive(generic.toPrimitive(listOf(stats), context), context).single())
        assertSame(PersistentDataType.INTEGER, pdcKey<Int>("test", "id").type)
        assertSame(PersistentDataType.BOOLEAN, PdcType.of<Boolean>())
        assertSame(UUIDType, PdcType.of<UUID>())
        assertEquals(Rank::class.java, PdcType.of<Rank>().complexType)
        assertEquals(List::class.java, PdcType.list<UUID>().complexType)
    }

    @Test fun tileUpdatesOnceAndIncompatibleValueIsNotReplaced() {
        val data = Mockito.mock(PersistentDataContainer::class.java)
        val tile = Mockito.mock(TileState::class.java)
        Mockito.`when`(tile.persistentDataContainer).thenReturn(data)
        Mockito.`when`(tile.isPlaced).thenReturn(true)
        Mockito.`when`(tile.update(false, false)).thenReturn(true)
        val id = pdcKey<String>("test", "id")
        tile.editPdc {
            set(id, "block")
            set(pdcKey<Int>("test", "level"), 4)
        }
        Mockito.verify(tile).update(false, false)
        Mockito.`when`(data.has(id.key)).thenReturn(true)
        assertThrows(IllegalArgumentException::class.java) { tile.pdc.getOrPut(id) { "new" } }
        Mockito.verify(tile).update(false, false)
    }

    @Test fun scopedBatchAndPersistentIdentity() {
        val values = mutableMapOf<NamespacedKey, Any>()
        val data = Mockito.mock(PersistentDataContainer::class.java) { call ->
            val args = call.arguments
            when (call.method.name) {
                "get" -> values[args[0]]
                "set" -> { values[args[0] as NamespacedKey] = args[2]; null }
                "has" -> args[0] in values
                "remove" -> { values.remove(args[0]); null }
                "getKeys" -> values.keys
                "isEmpty" -> values.isEmpty()
                else -> Mockito.RETURNS_DEFAULTS.answer(call)
            }
        }
        var commits = 0
        val stack = Mockito.mock(ItemStack::class.java) { call ->
            when (call.method.name) {
                "getPersistentDataContainer" -> data
                "editPersistentDataContainer" -> {
                    commits++
                    call.getArgument<Consumer<PersistentDataContainer>>(0).accept(data)
                    true
                }
                else -> Mockito.RETURNS_DEFAULTS.answer(call)
            }
        }
        val own = pdcKey<String>("own", "id")
        val other = pdcKey<String>("other", "id")
        lateinit var expired: PdcContainer
        stack.editPdc {
            expired = this
            this[own] = "one"
            this[other] = "two"
        }
        assertEquals(1, commits)
        assertThrows(IllegalStateException::class.java) { expired[own] }
        assertTrue(itemMatcher { pdc(own, "one") }.matches(stack))
        stack.pdc.clear("own")
        assertFalse(itemMatcher { pdc(own) }.matches(stack))
        assertNull(stack.pdc[own])
        assertEquals("two", stack.pdc.consume(other))
        assertTrue(stack.pdc.isEmpty)
        assertEquals("minecraft:ftid", ItemKeys.FTID.key.toString())
        assertEquals("minecraft:don-item", ItemKeys.DONITEM.key.toString())
        stack.typeId = "test_item"
        stack.pdc[ItemKeys.DONITEM] = true
        assertEquals("test_item", stack.pdc[ItemKeys.FTID])
        assertEquals(true, stack.pdc[ItemKeys.DONITEM])
        val uuid = stack.instanceId()
        val previous = commits
        assertEquals(uuid, stack.instanceId())
        assertEquals(previous, commits)
    }
}
