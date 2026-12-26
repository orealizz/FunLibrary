package su.funtime.library.hook.impl.hologram.type

import de.oliver.fancyholograms.api.FancyHologramsPlugin
import de.oliver.fancyholograms.api.data.TextHologramData
import de.oliver.fancyholograms.api.hologram.Hologram
import org.bukkit.Location
import su.funtime.library.hook.impl.hologram.ManagedHolograms

class FancyHologramsHook : ManagedHolograms<Hologram>() {
    private val manager = FancyHologramsPlugin.get().hologramManager

    override fun find(id: String): Hologram? = manager.getHologram(id).orElse(null)

    override fun spawn(id: String, location: Location, lines: List<String>): Hologram {
        val data = TextHologramData(id, location).setText(lines).setPersistent(false)
        return manager.create(data).also { manager.addHologram(it) }
    }

    override fun edit(hologram: Hologram, lines: List<String>) {
        (hologram.data as TextHologramData).setText(lines)
        hologram.updateHologram()
        hologram.refreshForViewers()
    }

    override fun relocate(hologram: Hologram, location: Location) {
        hologram.data.setLocation(location)
        hologram.updateHologram()
        hologram.refreshForViewers()
    }

    override fun delete(id: String, hologram: Hologram) = manager.removeHologram(hologram)
}
