package su.funtime.library.hook.impl.hologram.type

import org.bukkit.Location
import org.bukkit.plugin.Plugin
import su.funtime.library.hook.impl.hologram.ManagedHolograms

class DecentHologramsHook(plugin: Plugin) : ManagedHolograms<Any>() {
    private val api = plugin.javaClass.classLoader.loadClass("eu.decentsoftware.holograms.api.DHAPI")
    private val get = api.getMethod("getHologram", String::class.java)
    private val create = api.getMethod("createHologram", String::class.java, Location::class.java, List::class.java)
    private val update = api.getMethod("setHologramLines", get.returnType, List::class.java)
    private val remove = api.getMethod("removeHologram", String::class.java)

    override fun find(id: String): Any? = get.invoke(null, id)

    override fun spawn(id: String, location: Location, lines: List<String>): Any =
        create.invoke(null, id, location, lines)

    override fun edit(hologram: Any, lines: List<String>) {
        update.invoke(null, hologram, lines)
    }

    private val move by lazy { api.getMethod("moveHologram", get.returnType, Location::class.java) }

    override fun relocate(hologram: Any, location: Location) {
        move.invoke(null, hologram, location)
    }

    override fun delete(id: String, hologram: Any) {
        remove.invoke(null, id)
    }
}
