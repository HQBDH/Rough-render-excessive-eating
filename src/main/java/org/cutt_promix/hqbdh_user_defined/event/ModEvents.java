package org.cutt_promix.hqbdh_user_defined.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.*;

@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID)
public class ModEvents {

    // 用于追踪每个玩家放置的光源方块位置
    private static final Map<UUID, Set<BlockPos>> playerLightBlocks = new HashMap<>();

    // 用于追踪玩家上一次的位置，避免不必要的更新
    private static final Map<UUID, BlockPos> playerLastPos = new HashMap<>();

    // 护甲属性UUID
    private static final UUID ARMOR_UUID = UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E");

    // 光照范围（东西南北各12格）
    private static final int LIGHT_RANGE = 12;

    // 更新间隔（tick）
    private static final int UPDATE_INTERVAL = 5;

    /**
     * 为头盔槽位的熔炼台添加护甲属性
     */
    @SubscribeEvent
    public static void onItemAttributeModifier(ItemAttributeModifierEvent event) {
        if (event.getSlotType() == EquipmentSlot.HEAD) {
            ItemStack stack = event.getItemStack();
            if (stack.getItem() == ModItems.SMELTING_STATION.get()) {
                // 添加2点护甲值
                event.addModifier(Attributes.ARMOR, new AttributeModifier(
                        ARMOR_UUID,
                        "Smelting Station Armor",
                        2.0,
                        AttributeModifier.Operation.ADDITION
                ));
            }
        }
    }

    /**
     * 处理玩家每tick事件 - 动态光照
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;
        Level level = player.level();

        // 只在服务端处理
        if (level.isClientSide()) return;

        UUID playerId = player.getUUID();
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        boolean wearingStation = helmet.getItem() == ModItems.SMELTING_STATION.get();

        // 获取或创建玩家的光源集合
        Set<BlockPos> currentLights = playerLightBlocks.computeIfAbsent(playerId, k -> new HashSet<>());

        if (!wearingStation) {
            // 玩家没有穿戴熔炼台头盔，清除所有光源
            if (!currentLights.isEmpty()) {
                clearPlayerLights(level, currentLights);
                playerLastPos.remove(playerId);
            }
            return;
        }

        // 检查是否需要更新（每隔几tick或位置变化时）
        BlockPos currentPos = player.blockPosition();
        BlockPos lastPos = playerLastPos.get(playerId);

        boolean shouldUpdate = (player.tickCount % UPDATE_INTERVAL == 0) ||
                (lastPos == null) ||
                (!lastPos.equals(currentPos));

        if (shouldUpdate) {
            updateDynamicLighting(player, level, currentLights);
            playerLastPos.put(playerId, currentPos);
        }
    }

    /**
     * 玩家登出时清理光源
     */
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        UUID playerId = player.getUUID();
        Level level = player.level();

        if (!level.isClientSide()) {
            Set<BlockPos> lights = playerLightBlocks.remove(playerId);
            if (lights != null && !lights.isEmpty()) {
                clearPlayerLights(level, lights);
            }
            playerLastPos.remove(playerId);
        }
    }

    /**
     * 玩家死亡时清理光源
     */
    @SubscribeEvent
    public static void onPlayerDeath(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            Player original = event.getOriginal();
            UUID playerId = original.getUUID();
            Level level = original.level();

            if (!level.isClientSide()) {
                Set<BlockPos> lights = playerLightBlocks.remove(playerId);
                if (lights != null && !lights.isEmpty()) {
                    clearPlayerLights(level, lights);
                }
                playerLastPos.remove(playerId);
            }
        }
    }

    /**
     * 更新动态光照
     */
    private static void updateDynamicLighting(Player player, Level level, Set<BlockPos> currentLights) {
        BlockPos playerPos = player.blockPosition();
        Set<BlockPos> newLightPositions = new HashSet<>();

        // 玩家当前位置也放置光源
        addLightPosition(level, playerPos, newLightPositions);

        // 计算需要照亮的位置（东西南北方向各12格）
        for (int distance = 1; distance <= LIGHT_RANGE; distance++) {
            // 北
            addLightPosition(level, playerPos.north(distance), newLightPositions);
            // 南
            addLightPosition(level, playerPos.south(distance), newLightPositions);
            // 东
            addLightPosition(level, playerPos.east(distance), newLightPositions);
            // 西
            addLightPosition(level, playerPos.west(distance), newLightPositions);
        }

        // 同时也在对角线方向添加一些光源以获得更好的效果
        for (int distance = 1; distance <= LIGHT_RANGE / 2; distance++) {
            // 东北
            addLightPosition(level, playerPos.north(distance).east(distance), newLightPositions);
            // 东南
            addLightPosition(level, playerPos.south(distance).east(distance), newLightPositions);
            // 西北
            addLightPosition(level, playerPos.north(distance).west(distance), newLightPositions);
            // 西南
            addLightPosition(level, playerPos.south(distance).west(distance), newLightPositions);
        }

        // 移除不再需要的光源
        Set<BlockPos> toRemove = new HashSet<>();
        for (BlockPos pos : currentLights) {
            if (!newLightPositions.contains(pos)) {
                toRemove.add(pos);
                removeLightBlock(level, pos);
            }
        }
        currentLights.removeAll(toRemove);

        // 添加新的光源
        for (BlockPos pos : newLightPositions) {
            if (!currentLights.contains(pos)) {
                if (placeLightBlock(level, pos)) {
                    currentLights.add(pos);
                }
            }
        }
    }

    /**
     * 添加光源位置到集合（检查是否可以放置）
     */
    private static void addLightPosition(Level level, BlockPos pos, Set<BlockPos> positions) {
        // 检查该位置上下范围内是否有空气方块可以放置光源
        for (int y = -2; y <= 2; y++) {
            BlockPos checkPos = pos.above(y);
            if (canPlaceLight(level, checkPos)) {
                positions.add(checkPos);
                return;
            }
        }
    }

    /**
     * 检查是否可以在该位置放置光源
     */
    private static boolean canPlaceLight(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        // 只在空气或洞穴空气中放置
        return state.isAir();
    }

    /**
     * 放置光源方块
     */
    private static boolean placeLightBlock(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState currentState = level.getBlockState(pos);

        if (currentState.isAir()) {
            // 使用光源方块（这里使用light方块，亮度15）
            level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(
                    net.minecraft.world.level.block.LightBlock.LEVEL, 15), 2);
            return true;
        }
        return false;
    }

    /**
     * 移除光源方块
     */
    private static void removeLightBlock(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return;
        BlockState state = level.getBlockState(pos);

        // 只移除我们放置的光源方块
        if (state.is(Blocks.LIGHT)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /**
     * 清除玩家的所有光源
     */
    private static void clearPlayerLights(Level level, Set<BlockPos> lights) {
        for (BlockPos pos : lights) {
            removeLightBlock(level, pos);
        }
        lights.clear();
    }
}
