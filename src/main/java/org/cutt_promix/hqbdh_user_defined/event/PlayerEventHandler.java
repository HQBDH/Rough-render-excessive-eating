package org.cutt_promix.hqbdh_user_defined.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.client.SelectionHandler;
import org.cutt_promix.hqbdh_user_defined.network.ModNetworking;
import org.cutt_promix.hqbdh_user_defined.network.SelectionModeStatePacket;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 玩家事件处理
 */
@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerEventHandler {

    // 记录玩家上一次的主手物品
    private static final Map<UUID, ItemStack> lastMainHandItems = new HashMap<>();
    // 记录玩家上一次的副手物品
    private static final Map<UUID, ItemStack> lastOffHandItems = new HashMap<>();

    /**
     * 每tick检查玩家是否切换了手持物品
     * 如果不再持有作者手杖，自动退出框选模式
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;

        // 只在服务端处理
        if (player.level().isClientSide()) return;
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        UUID uuid = player.getUUID();
        ItemStack currentMain = player.getMainHandItem();
        ItemStack currentOff = player.getOffhandItem();
        ItemStack lastMain = lastMainHandItems.get(uuid);
        ItemStack lastOff = lastOffHandItems.get(uuid);

        // 更新记录
        boolean mainChanged = lastMain == null || !ItemStack.isSameItem(currentMain, lastMain);
        boolean offChanged = lastOff == null || !ItemStack.isSameItem(currentOff, lastOff);

        if (mainChanged) {
            lastMainHandItems.put(uuid, currentMain.copy());
        }
        if (offChanged) {
            lastOffHandItems.put(uuid, currentOff.copy());
        }

        // 如果物品发生变化，检查是否需要退出框选模式
        if (mainChanged || offChanged) {
            boolean wasHoldingStick = (lastMain != null && lastMain.getItem() == ModItems.AUTHOR_STICK.get()) ||
                    (lastOff != null && lastOff.getItem() == ModItems.AUTHOR_STICK.get());

            boolean nowHoldingStick = currentMain.getItem() == ModItems.AUTHOR_STICK.get() ||
                    currentOff.getItem() == ModItems.AUTHOR_STICK.get();

            // 如果之前拿着手杖，现在不拿了，且处于框选模式
            if (wasHoldingStick && !nowHoldingStick && SelectionHandler.isInSelectionMode(player)) {
                SelectionHandler.exitSelectionMode(player);
                // 同步到客户端
                ModNetworking.sendToPlayer(new SelectionModeStatePacket(false), serverPlayer);
            }
        }
    }

    /**
     * 玩家登出时清理数据
     */
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        SelectionHandler.cleanupPlayer(uuid);
        lastMainHandItems.remove(uuid);
        lastOffHandItems.remove(uuid);
    }

    /**
     * 玩家登入时初始化
     */
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        UUID uuid = player.getUUID();

        // 初始化物品记录
        lastMainHandItems.put(uuid, player.getMainHandItem().copy());
        lastOffHandItems.put(uuid, player.getOffhandItem().copy());
    }
}
