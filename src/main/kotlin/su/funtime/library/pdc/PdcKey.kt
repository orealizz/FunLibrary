package su.funtime.library.pdc

import org.bukkit.NamespacedKey
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.Plugin
import su.funtime.library.pdc.type.PdcType

data class PdcKey<T : Any>(val key: NamespacedKey, val type: PersistentDataType<*, T>)

inline fun <reified T : Any> pdcKey(key: NamespacedKey) = PdcKey(key, PdcType.of<T>())
inline fun <reified T : Any> pdcKey(namespace: String, key: String) = pdcKey<T>(NamespacedKey(namespace, key))
inline fun <reified T : Any> pdcKey(plugin: Plugin, key: String) = pdcKey<T>(NamespacedKey(plugin, key))

fun <T : Any> pdcKey(key: NamespacedKey, type: PersistentDataType<*, T>) = PdcKey(key, type)
fun <T : Any> pdcKey(namespace: String, key: String, type: PersistentDataType<*, T>) =
    PdcKey(NamespacedKey(namespace, key), type)
fun <T : Any> pdcKey(plugin: Plugin, key: String, type: PersistentDataType<*, T>) =
    PdcKey(NamespacedKey(plugin, key), type)
