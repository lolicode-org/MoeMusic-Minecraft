package org.lolicode.moemusic.platform.permission

import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.permissions.Permission
import net.minecraft.server.permissions.PermissionLevel
import org.lolicode.moemusic.core.permission.PermissionNodes
import java.util.function.Predicate

/**
 * Optional platform hook for advanced permission providers such as fabric-permissions-api.
 *
 * Implementations live in loader-specific modules and are installed into [PermissionResolver]
 * during platform bootstrap.
 */
interface AdvancedPermissionChecker {
    fun hasPermission(source: CommandSourceStack, permission: String, fallbackLevel: PermissionLevel?): Boolean

    fun hasPermission(player: ServerPlayer, permission: String, fallbackLevel: PermissionLevel?): Boolean
}

/**
 * Optional loader hook for creating Brigadier `.requires(...)` predicates compatible with
 * Minecraft 26.4's `CommandBox` validation.
 *
 * Minecraft 26.4 rejects raw [Predicate] lambdas in command trees at world load time.
 * Loaders that extend `CommandBox` (such as Fabric's `fabric-permission-api-v1`
 * `PermissionPredicates`) can install a factory here to retain dynamic per-player command
 * visibility; loaders without such a hook leave this unset so command nodes use vanilla's
 * default always-pass predicate while execution handlers enforce [PermissionResolver.hasPermission].
 */
interface CommandRequirementFactory {
    fun requirePermission(permission: PermissionNodes.Node): Predicate<CommandSourceStack>

    fun requireSkipPermission(): Predicate<CommandSourceStack>
}

/**
 * Shared permission resolution for both Brigadier commands and packet-driven actions.
 *
 * Resolution order:
 * 1. Singleplayer world owner (for levels <= 4) and console command sources are allowed.
 * 2. If the current platform installed an [AdvancedPermissionChecker], delegate to it.
 * 3. Otherwise fall back to vanilla command permission levels (levels 0-4; level 5 is denied).
 */
object PermissionResolver {

    @Volatile
    private var advancedChecker: AdvancedPermissionChecker? = null

    @Volatile
    private var commandRequirementFactory: CommandRequirementFactory? = null

    fun installAdvancedChecker(checker: AdvancedPermissionChecker?) {
        advancedChecker = checker
    }

    fun installCommandRequirementFactory(factory: CommandRequirementFactory?) {
        commandRequirementFactory = factory
    }

    internal fun commandRequirement(permission: PermissionNodes.Node): Predicate<CommandSourceStack>? =
        commandRequirementFactory?.requirePermission(permission)

    internal fun skipCommandRequirement(): Predicate<CommandSourceStack>? =
        commandRequirementFactory?.requireSkipPermission()

    internal fun hasPermission(player: ServerPlayer, permission: PermissionNodes.Node): Boolean =
        hasPermission(player, permission.id, permission.defaultLevel())

    internal fun hasPermission(source: CommandSourceStack, permission: PermissionNodes.Node): Boolean =
        hasPermission(source, permission.id, permission.defaultLevel())

    internal fun hasAnyPermission(source: CommandSourceStack, vararg permissions: PermissionNodes.Node): Boolean =
        permissions.any { hasPermission(source, it) }

    fun hasPermission(player: ServerPlayer, permission: String, defaultLevel: Int): Boolean {
        val clampedLevel = clampLevel(defaultLevel)
        if (clampedLevel <= PermissionNodes.MAX_VANILLA_LEVEL && player.level().server.isSingleplayerOwner(player.nameAndId())) {
            return true
        }

        val permissionLevel = if (clampedLevel <= PermissionNodes.MAX_VANILLA_LEVEL) {
            PermissionLevel.byId(clampedLevel)
        } else {
            null
        }

        val checker = advancedChecker
        if (checker != null) {
            return checker.hasPermission(player, permission, permissionLevel)
        }

        return permissionLevel != null && player.permissions().hasPermission(Permission.HasCommandLevel(permissionLevel))
    }

    internal fun hasPermission(source: CommandSourceStack, permission: String, defaultLevel: Int): Boolean {
        val player = source.player
        if (player != null) return hasPermission(player, permission, defaultLevel)
        if (isConsole(source)) return true

        val clampedLevel = clampLevel(defaultLevel)
        val permissionLevel = if (clampedLevel <= PermissionNodes.MAX_VANILLA_LEVEL) {
            PermissionLevel.byId(clampedLevel)
        } else {
            null
        }

        val checker = advancedChecker
        if (checker != null) {
            return checker.hasPermission(source, permission, permissionLevel)
        }

        return permissionLevel != null && source.permissions().hasPermission(Permission.HasCommandLevel(permissionLevel))
    }

    private fun clampLevel(level: Int): Int =
        level.coerceIn(PermissionNodes.MIN_DEFAULT_LEVEL, PermissionNodes.MAX_DEFAULT_LEVEL)

    /**
     * Console command sources use the default "Server" name and have no backing entity.
     *
     * This intentionally excludes command blocks and other automated sources.
     */
    private fun isConsole(source: CommandSourceStack): Boolean =
        source.entity == null && source.textName == "Server"
}
