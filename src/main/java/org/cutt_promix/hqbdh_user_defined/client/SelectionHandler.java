package org.cutt_promix.hqbdh_user_defined.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 管理玩家的框选状态
 * 此类在客户端和服务端都会运行，各自维护状态
 * 通过网络包保持同步
 */
public class SelectionHandler {

    // 框选模式状态
    private static final Map<UUID, Boolean> selectionMode = new HashMap<>();
    // 第一个选择点
    private static final Map<UUID, BlockPos> firstPositions = new HashMap<>();

    /**
     * 检查玩家是否处于框选模式
     */
    public static boolean isInSelectionMode(Player player) {
        if (player == null) return false;
        return selectionMode.getOrDefault(player.getUUID(), false);
    }

    /**
     * 切换框选模式（服务端调用，会同步到客户端）
     */
    public static void toggleSelectionMode(Player player) {
        if (player == null) return;
        UUID uuid = player.getUUID();
        boolean current = selectionMode.getOrDefault(uuid, false);
        boolean newState = !current;
        selectionMode.put(uuid, newState);

        if (!newState) {
            // 退出时清理选择点
            firstPositions.remove(uuid);
        }
    }

    /**
     * 直接设置框选模式状态（用于网络同步）
     */
    public static void setSelectionMode(Player player, boolean mode) {
        if (player == null) return;
        UUID uuid = player.getUUID();
        selectionMode.put(uuid, mode);

        if (!mode) {
            firstPositions.remove(uuid);
        }
    }

    /**
     * 获取当前框选模式状态
     */
    public static boolean getSelectionMode(Player player) {
        if (player == null) return false;
        return selectionMode.getOrDefault(player.getUUID(), false);
    }

    /**
     * 退出框选模式
     */
    public static void exitSelectionMode(Player player) {
        if (player == null) return;
        selectionMode.put(player.getUUID(), false);
        firstPositions.remove(player.getUUID());
    }

    /**
     * 获取第一个选择点
     */
    public static BlockPos getFirstPos(Player player) {
        if (player == null) return null;
        return firstPositions.get(player.getUUID());
    }

    /**
     * 设置第一个选择点
     */
    public static void setFirstPos(Player player, BlockPos pos) {
        if (player == null) return;
        firstPositions.put(player.getUUID(), pos);
    }

    /**
     * 清除选择点（但不退出框选模式）
     */
    public static void clearSelection(Player player) {
        if (player == null) return;
        firstPositions.remove(player.getUUID());
    }

    /**
     * 完全清理玩家数据（玩家退出时调用）
     */
    public static void cleanupPlayer(UUID uuid) {
        selectionMode.remove(uuid);
        firstPositions.remove(uuid);
    }
}
