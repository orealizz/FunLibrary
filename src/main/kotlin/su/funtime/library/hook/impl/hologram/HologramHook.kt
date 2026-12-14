package su.funtime.library.hook.impl.hologram

import org.bukkit.Location

interface HologramHook : AutoCloseable {
    val ids: Set<String>
    fun exists(id: String): Boolean
    fun create(id: String, location: Location, lines: List<String>): Boolean
    fun update(id: String, lines: List<String>): Boolean
    fun remove(id: String): Boolean
    fun move(id: String, location: Location): Boolean
    fun getLocation(id: String): Location?
    fun getLines(id: String): List<String>?
    fun getLine(id: String, index: Int) = getLines(id)?.getOrNull(index)
    fun lineCount(id: String) = getLines(id)?.size ?: 0
    fun addLine(id: String, line: String) = addLines(id, listOf(line))
    fun addLines(id: String, lines: List<String>) = change(id) { addAll(lines) }
    fun insertLine(id: String, index: Int, line: String) = change(id) {
        if (index !in 0..size) return@change false
        add(index, line)
        true
    }

    fun setLine(id: String, index: Int, line: String) = change(id) {
        if (index !in indices) return@change false
        this[index] = line
        true
    }

    fun removeLine(id: String, index: Int) = change(id) {
        if (index !in indices) return@change false
        removeAt(index)
        true
    }

    fun clearLines(id: String) = update(id, emptyList())
    fun copy(id: String, newId: String, location: Location): Boolean {
        val lines = getLines(id) ?: return false
        return create(newId, location, lines)
    }

    private fun change(id: String, action: MutableList<String>.() -> Boolean): Boolean {
        val lines = getLines(id)?.toMutableList() ?: return false
        return lines.action() && update(id, lines)
    }

    fun clear()
}

abstract class ManagedHolograms<T : Any> : HologramHook {
    private class Entry<T>(val handle: T, var location: Location, var lines: List<String>)
    private val owned = mutableMapOf<String, Entry<T>>()
    override val ids get() = owned.keys.filter { exists(it) }.toSet()

    protected abstract fun find(id: String): T?
    protected abstract fun spawn(id: String, location: Location, lines: List<String>): T
    protected abstract fun edit(hologram: T, lines: List<String>)
    protected abstract fun relocate(hologram: T, location: Location)
    protected abstract fun delete(id: String, hologram: T)

    private fun entry(id: String) = owned[id]?.takeIf { find(id) === it.handle }

    override fun exists(id: String) = entry(id) != null
    override fun getLines(id: String) = entry(id)?.lines?.toList()
    override fun getLocation(id: String) = entry(id)?.location?.clone()

    override fun create(id: String, location: Location, lines: List<String>): Boolean {
        require(id.matches(Regex("[a-zA-Z0-9_-]+"))) { "Недопустимый идентификатор голограммы" }
        if (find(id) != null) return false
        val handle = spawn(id, location.clone(), lines.toMutableList())
        owned[id] = Entry(handle, location.clone(), lines.toList())
        return true
    }

    override fun update(id: String, lines: List<String>): Boolean {
        val entry = entry(id) ?: return false
        edit(entry.handle, lines.toMutableList())
        entry.lines = lines.toList()
        return true
    }

    override fun move(id: String, location: Location): Boolean {
        val entry = entry(id) ?: return false
        relocate(entry.handle, location.clone())
        entry.location = location.clone()
        return true
    }

    override fun remove(id: String): Boolean {
        val entry = entry(id)
        if (entry != null) delete(id, entry.handle)
        owned.remove(id)
        return entry != null
    }

    override fun clear() {
        owned.keys.toList().forEach { remove(it) }
    }

    override fun close() = clear()
}
