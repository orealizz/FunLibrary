package su.funtime.library.hook

import java.time.Duration
import java.util.UUID
import java.util.concurrent.CompletableFuture

interface PermissionsHook {
    fun groupExists(group: String): Boolean
    fun online(name: String, action: (UUID) -> CompletableFuture<Boolean>): Boolean

    fun getGroups(uuid: UUID): CompletableFuture<Set<String>>

    fun hasGroup(uuid: UUID, group: String): CompletableFuture<Boolean>

    fun getPrimaryGroup(uuid: UUID): CompletableFuture<String>

    fun getPrefix(uuid: UUID): CompletableFuture<String?>

    fun getSuffix(uuid: UUID): CompletableFuture<String?>

    fun getPermissions(uuid: UUID): CompletableFuture<Map<String, Boolean>>

    fun hasPermission(uuid: UUID, permission: String): CompletableFuture<Boolean>

    fun setGroup(uuid: UUID, group: String): CompletableFuture<Boolean>
    fun setGroup(name: String, group: String): Boolean = online(name) { setGroup(it, group) }

    fun addGroup(uuid: UUID, group: String): CompletableFuture<Boolean>
    fun addGroup(name: String, group: String): Boolean = online(name) { addGroup(it, group) }

    fun setTempGroup(uuid: UUID, group: String, period: Duration): CompletableFuture<Boolean>
    fun setTempGroup(name: String, group: String, period: Duration): Boolean = online(name) { setTempGroup(it, group, period) }

    fun addTempGroup(uuid: UUID, group: String, period: Duration): CompletableFuture<Boolean>
    fun addTempGroup(name: String, group: String, period: Duration): Boolean = online(name) { addTempGroup(it, group, period) }

    fun removeGroup(uuid: UUID, group: String): CompletableFuture<Boolean>
    fun removeGroup(name: String, group: String): Boolean = online(name) { removeGroup(it, group) }

    fun setPrimaryGroup(uuid: UUID, group: String): CompletableFuture<Boolean>
    fun setPrimaryGroup(name: String, group: String): Boolean = online(name) { setPrimaryGroup(it, group) }

    fun addPermission(uuid: UUID, permission: String): CompletableFuture<Boolean>
    fun addPermission(name: String, permission: String): Boolean = online(name) { addPermission(it, permission) }

    fun setPermission(uuid: UUID, permission: String, value: Boolean): CompletableFuture<Boolean>
    fun setPermission(name: String, permission: String, value: Boolean): Boolean = online(name) { setPermission(it, permission, value) }

    fun addTempPermission(uuid: UUID, permission: String, period: Duration): CompletableFuture<Boolean>
    fun addTempPermission(name: String, permission: String, period: Duration): Boolean = online(name) { addTempPermission(it, permission, period) }

    fun setTempPermission(uuid: UUID, permission: String, period: Duration): CompletableFuture<Boolean>
    fun setTempPermission(name: String, permission: String, period: Duration): Boolean = online(name) { setTempPermission(it, permission, period) }

    fun removePermission(uuid: UUID, permission: String): CompletableFuture<Boolean>
    fun removePermission(name: String, permission: String): Boolean = online(name) { removePermission(it, permission) }

    fun clearGroups(uuid: UUID): CompletableFuture<Boolean>
    fun clearGroups(name: String): Boolean = online(name) { clearGroups(it) }

    fun clearTempGroups(uuid: UUID): CompletableFuture<Boolean>
    fun clearTempGroups(name: String): Boolean = online(name) { clearTempGroups(it) }

    fun clearPermissions(uuid: UUID): CompletableFuture<Boolean>
    fun clearPermissions(name: String): Boolean = online(name) { clearPermissions(it) }

    fun clearTempPermissions(uuid: UUID): CompletableFuture<Boolean>
    fun clearTempPermissions(name: String): Boolean = online(name) { clearTempPermissions(it) }

    fun clear(uuid: UUID): CompletableFuture<Boolean>
    fun clear(name: String): Boolean = online(name) { clear(it) }
}
