package su.funtime.library.hook.impl

import net.luckperms.api.LuckPerms
import net.luckperms.api.model.data.TemporaryNodeMergeStrategy.ADD_NEW_DURATION_TO_EXISTING
import net.luckperms.api.model.user.User
import net.luckperms.api.node.Node
import net.luckperms.api.node.types.InheritanceNode
import net.luckperms.api.node.types.PermissionNode
import org.bukkit.Bukkit
import su.funtime.library.hook.PermissionsHook
import su.funtime.library.utility.LoggerUtility
import java.time.Duration
import java.util.UUID
import java.util.concurrent.CompletableFuture

class LuckPermsHook(private val api: LuckPerms, private val log: LoggerUtility) : PermissionsHook {
    override fun groupExists(group: String) = api.groupManager.isLoaded(group)

    override fun getGroups(uuid: UUID) = query(uuid) { user ->
        user.global().filterIsInstance<InheritanceNode>().filter { it.value }.map { it.groupName }.toSet()
    }

    override fun hasGroup(uuid: UUID, group: String) =
        getGroups(uuid).thenApply { groups -> groups.any { it.equals(group, true) } }

    override fun getPrimaryGroup(uuid: UUID) = query(uuid) { it.primaryGroup }
    override fun getPrefix(uuid: UUID) = query(uuid) { it.cachedData.metaData.prefix }
    override fun getSuffix(uuid: UUID) = query(uuid) { it.cachedData.metaData.suffix }

    override fun getPermissions(uuid: UUID) = query(uuid) { user ->
        user.global().filterIsInstance<PermissionNode>().associate { it.key to it.value }
    }

    override fun hasPermission(uuid: UUID, permission: String) = query(uuid) {
        it.cachedData.permissionData.checkPermission(permission).asBoolean()
    }

    override fun setGroup(uuid: UUID, group: String) = changeGroup(uuid, group, null, true)
    override fun addGroup(uuid: UUID, group: String) = changeGroup(uuid, group, null, false)
    override fun setTempGroup(uuid: UUID, group: String, period: Duration) = changeGroup(uuid, group, period, true)
    override fun addTempGroup(uuid: UUID, group: String, period: Duration) = changeGroup(uuid, group, period, false)

    override fun removeGroup(uuid: UUID, group: String) = erase(uuid) {
        it is InheritanceNode && it.groupName.equals(group, true)
    }

    override fun setPrimaryGroup(uuid: UUID, group: String) = modify(uuid) { user ->
        val node = user.global().filterIsInstance<InheritanceNode>()
            .firstOrNull { it.value && it.groupName.equals(group, true) } ?: return@modify false
        user.setPrimaryGroup(node.groupName).wasSuccessful()
    }

    override fun addPermission(uuid: UUID, permission: String) = grant(uuid, permission, true, null, false)
    override fun setPermission(uuid: UUID, permission: String, value: Boolean) = grant(uuid, permission, value, null, true)
    override fun addTempPermission(uuid: UUID, permission: String, period: Duration) = grant(uuid, permission, true, period, false)
    override fun setTempPermission(uuid: UUID, permission: String, period: Duration) = grant(uuid, permission, true, period, true)

    override fun removePermission(uuid: UUID, permission: String) = erase(uuid) {
        it is PermissionNode && it.key.equals(permission, true)
    }

    override fun clearGroups(uuid: UUID) = erase(uuid) { it is InheritanceNode }
    override fun clearTempGroups(uuid: UUID) = erase(uuid) { it is InheritanceNode && it.hasExpiry() }
    override fun clearPermissions(uuid: UUID) = erase(uuid) { it is PermissionNode }
    override fun clearTempPermissions(uuid: UUID) = erase(uuid) { it is PermissionNode && it.hasExpiry() }
    override fun clear(uuid: UUID) = erase(uuid) { it is PermissionNode || it is InheritanceNode }

    private fun changeGroup(uuid: UUID, group: String, period: Duration?, replace: Boolean): CompletableFuture<Boolean> {
        val target = api.groupManager.getGroup(group) ?: return CompletableFuture.completedFuture(false)
        val builder = InheritanceNode.builder(target)
        if (period != null) builder.expiry(checked(period))
        val node = builder.build()
        return modify(uuid) { user ->
            val removed = replace && user.erase {
                it is InheritanceNode && it.value && (period == null || it.hasExpiry())
            }
            val added = user.insert(node)
            if (replace && period == null && (added || removed)) user.setPrimaryGroup(target.name)
            added || removed
        }
    }

    private fun grant(uuid: UUID, permission: String, value: Boolean, period: Duration?, replace: Boolean): CompletableFuture<Boolean> {
        require(permission.isNotBlank()) { "Право не может быть пустым" }
        val builder = PermissionNode.builder(permission).value(value)
        if (period != null) builder.expiry(checked(period))
        val node = builder.build()
        return modify(uuid) { user ->
            if (replace) user.erase {
                it is PermissionNode && it.key.equals(permission, true) && (period == null || it.hasExpiry())
            }
            user.insert(node)
        }
    }

    private fun checked(period: Duration): Duration {
        require(period >= Duration.ofSeconds(1)) { "Срок должен быть не меньше секунды" }
        return period
    }

    private fun User.insert(node: Node) = if (node.hasExpiry()) {
        data().add(node, ADD_NEW_DURATION_TO_EXISTING).result.wasSuccessful()
    } else data().add(node).wasSuccessful()

    private fun User.global() = data().toCollection().filter { it.contexts.isEmpty && !it.hasExpired() }

    private fun User.erase(matches: (Node) -> Boolean): Boolean {
        var changed = false
        for (node in data().toCollection().filter { it.contexts.isEmpty && matches(it) }) {
            if (data().remove(node).wasSuccessful()) changed = true
        }
        return changed
    }

    private fun erase(uuid: UUID, matches: (Node) -> Boolean) = modify(uuid) { it.erase(matches) }

    private fun <T> query(uuid: UUID, action: (User) -> T): CompletableFuture<T> =
        api.userManager.loadUser(uuid).thenApply(action)

    private fun modify(uuid: UUID, action: (User) -> Boolean): CompletableFuture<Boolean> {
        var changed = false
        return api.userManager.modifyUser(uuid) { changed = action(it) }.thenApply { changed }
    }

    override fun online(name: String, action: (UUID) -> CompletableFuture<Boolean>): Boolean {
        val player = Bukkit.getPlayerExact(name) ?: return false
        action(player.uniqueId).whenComplete { _, error ->
            if (error != null) log.error("Ошибка при изменении прав игрока $name", error)
        }
        return true
    }
}
