package su.funtime.library.game.item

import net.kyori.adventure.text.Component
import io.papermc.paper.datacomponent.DataComponentType
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.inventory.meta.PotionMeta
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito
import su.funtime.library.expression.ExpressionEngine
import su.funtime.library.extension.edit
import su.funtime.library.extension.matches
import java.nio.file.Files
import java.nio.file.Path

class ItemTest {
    private fun stack(initial: Int): ItemStack {
        var count = initial
        return Mockito.mock(ItemStack::class.java) { call ->
            when (call.method.name) {
                "getAmount" -> count
                "setAmount" -> { count = call.getArgument(0); null }
                "clone" -> stack(count)
                else -> Mockito.RETURNS_DEFAULTS.answer(call)
            }
        }
    }

    @Test fun builderBatchesMeta() {
        val item = Mockito.mock(ItemStack::class.java)
        val meta = Mockito.mock(ItemMeta::class.java)
        Mockito.`when`(item.itemMeta).thenReturn(meta)
        Mockito.`when`(item.setItemMeta(meta)).thenReturn(true)
        assertSame(item, item.edit {
            name(Component.text("Тест"))
            unbreakable()
            glint(false)
        })
        Mockito.verify(item).itemMeta
        Mockito.verify(item).setItemMeta(meta)
        Mockito.verify(meta).customName(Component.text("Тест"))
        Mockito.verify(meta).setUnbreakable(true)
        Mockito.verify(meta).setEnchantmentGlintOverride(false)
        assertThrows(IllegalArgumentException::class.java) { item.edit { meta<PotionMeta> {} } }
    }

    @Test fun componentEditSeparatesMetaSnapshots() {
        val stack = Mockito.mock(ItemStack::class.java)
        val flag = Mockito.mock(DataComponentType.NonValued::class.java)
        val before = Mockito.mock(ItemMeta::class.java)
        val after = Mockito.mock(ItemMeta::class.java)
        Mockito.`when`(stack.itemMeta).thenReturn(before, after)
        Mockito.`when`(stack.setItemMeta(before)).thenReturn(true)
        Mockito.`when`(stack.setItemMeta(after)).thenReturn(true)
        stack.edit {
            unbreakable()
            data(flag)
            glint(false)
        }
        val order = Mockito.inOrder(stack)
        order.verify(stack).setItemMeta(before)
        order.verify(stack).setData(flag)
        order.verify(stack).setItemMeta(after)
    }

    @Test fun compositeMatcher() {
        val small = itemMatcher { amount(1..5) }
        val even = itemMatcher { where { it.amount % 2 == 0 } }
        assertTrue(stack(2).matches(small and even))
        assertTrue(stack(8).matches(!small and even))
        assertTrue(stack(3).matches(small or even))
        assertFalse((!even).matches(null))
        assertFalse(stack(7).matches(small or even))
    }

    @Test fun templatesAreIndependent() {
        val source = stack(2)
        val registry = ItemRegistry(ExpressionEngine())
        registry.register("sample", ItemTemplate.from(source))
        source.amount = 7
        val first = registry.create("sample")
        first.amount = 4
        val second = registry.create("sample")
        assertNotSame(first, second)
        assertEquals(2, second.amount)
        assertEquals(7, source.amount)
        assertTrue(registry.unregister("sample"))
        assertFalse("sample" in registry)
    }

    @Test fun yamlExpressionsAndAtomicReload(@TempDir dir: Path) {
        val file = dir.resolve("items.yml")
        val yaml = """
            sample:
              material: STONE
              amount:
                expression: "level + 1"
              damage:
                expression: "10 + level * 2.5"
              name: "<item>"
              lore:
                - "10 + 3"
              pdc:
                funitems:damage:
                  type: double
                  expression: damage
        """.trimIndent()
        val registry = ItemRegistry(ExpressionEngine(), file)
        val material = Mockito.mock(Material::class.java)
        Mockito.`when`(material.isItem).thenReturn(true)
        val data = Mockito.mock(PersistentDataContainer::class.java)
        val meta = Mockito.mock(ItemMeta::class.java)
        Mockito.`when`(meta.persistentDataContainer).thenReturn(data)
        val item = Mockito.mock(ItemStack::class.java)
        Mockito.`when`(item.itemMeta).thenReturn(meta)
        Mockito.`when`(item.setItemMeta(meta)).thenReturn(true)
        Mockito.mockStatic(Material::class.java).use { materials ->
            materials.`when`<Material> { Material.matchMaterial("STONE") }.thenReturn(material)
            Mockito.mockStatic(ItemStack::class.java).use { stacks ->
                stacks.`when`<ItemStack> { ItemStack.of(material) }.thenReturn(item)
                Files.writeString(file, yaml)
                registry.reload().getOrThrow()
                val original = registry["sample"]
                Files.writeString(file, yaml.replace("level + 1", "level +"))
                assertTrue(registry.reload().isFailure)
                assertSame(original, registry["sample"])
                registry.create("sample", "level" to 4, "item" to "<red>Stone")
                Mockito.verify(item).amount = 5
                Mockito.verify(meta).customName(Component.text("<red>Stone"))
                Mockito.verify(meta).lore(listOf(Component.text("10 + 3")))
                Mockito.verify(data).set(NamespacedKey("funitems", "damage"), PersistentDataType.DOUBLE, 20.0)
            }
        }
    }

    @Test fun failedReloadDoesNotReplaceTemplates(@TempDir dir: Path) {
        val file = dir.resolve("items.yml")
        val registry = ItemRegistry(ExpressionEngine(), file)
        registry.register("sample", ItemTemplate.from(stack(3)))
        Files.writeString(file, "bad: [")
        assertTrue(registry.reload().isFailure)
        assertEquals(3, registry.create("sample").amount)
    }
}
