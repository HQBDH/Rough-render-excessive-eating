package org.cutt_promix.hqbdh_user_defined.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.effect.ModMobEffects;
import org.cutt_promix.hqbdh_user_defined.network.ModNetworking;
import org.cutt_promix.hqbdh_user_defined.network.OilFlyingSyncPacket;

/**
 * 油浸效果事件处理器
 * - 水中浮力（缓慢上升）
 * - 雨中飞行
 * - 火焰伤害加倍
 */
@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID)
public class OilEffectEventHandler {

    // 水中上升加速度
    private static final double WATER_BUOYANCY = 0.01;

    /**
     * 处理火焰伤害加倍
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        // 检查是否有油浸效果
        if (!entity.hasEffect(ModMobEffects.OIL_SOAKED.get())) {
            return;
        }

        DamageSource source = event.getSource();

        // 检查是否是火焰伤害（使用is_fire标签）
        if (source.is(DamageTypeTags.IS_FIRE)) {
            // 获取当前伤害（已经过其他减免计算）
            float currentDamage = event.getAmount();
            // 伤害翻倍
            event.setAmount(currentDamage * 2.0f);
        }
    }

    /**
     * 处理玩家的水中浮力和雨中飞行
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;
        Level level = player.level();

        // 检查是否有油浸效果
        MobEffectInstance effect = player.getEffect(ModMobEffects.OIL_SOAKED.get());
        if (effect == null) {
            // 没有效果时，如果正在飞行且不是创造模式，停止飞行
            handleNoEffect(player);
            return;
        }

        // ========== 水中浮力处理 ==========
        if (player.isInWater() || player.isInWaterOrBubble()) {
            handleWaterBuoyancy(player);
        }

        // ========== 雨中飞行处理（仅服务端）==========
        if (!level.isClientSide()) {
            handleRainFlight(player, level);
        }
    }

    /**
     * 处理没有油浸效果时的状态清理
     */
    private static void handleNoEffect(Player player) {
        if (player.level().isClientSide()) return;

        // 检查是否因为油效果而在飞行
        if (player.getPersistentData().getBoolean("OilFlying")) {
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.getPersistentData().remove("OilFlying");

                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.onUpdateAbilities();
                    // 同步到客户端
                    ModNetworking.sendToPlayer(
                            new OilFlyingSyncPacket(false, false, false),
                            serverPlayer
                    );
                }
            }
        }
    }

    /**
     * 处理水中浮力 - 缓慢上升
     */
    private static void handleWaterBuoyancy(Player player) {
        Vec3 motion = player.getDeltaMovement();

        // 如果玩家在水中且没有主动向下游（按住Shift）
        if (!player.isShiftKeyDown()) {
            // 添加向上的加速度
            player.setDeltaMovement(motion.x, motion.y + WATER_BUOYANCY, motion.z);
        }
    }

    /**
     * 处理雨中飞行
     */
    private static void handleRainFlight(Player player, Level level) {
        BlockPos playerPos = player.blockPosition();

        // 检查是否正在下雨且玩家暴露在雨中
        boolean isExposedToRain = isPlayerExposedToRain(level, playerPos);
        boolean currentlyOilFlying = player.getPersistentData().getBoolean("OilFlying");

        if (isExposedToRain) {
            // 启用飞行能力
            if (!player.getAbilities().mayfly || !currentlyOilFlying) {
                player.getAbilities().mayfly = true;
                player.getPersistentData().putBoolean("OilFlying", true);

                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.onUpdateAbilities();
                    // 同步到客户端
                    ModNetworking.sendToPlayer(
                            new OilFlyingSyncPacket(true, player.getAbilities().flying, true),
                            serverPlayer
                    );
                }
            }
        } else {
            // 如果是因为油效果获得的飞行，则禁用
            if (currentlyOilFlying) {
                if (!player.isCreative() && !player.isSpectator()) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.getPersistentData().remove("OilFlying");

                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.onUpdateAbilities();
                        // 同步到客户端
                        ModNetworking.sendToPlayer(
                                new OilFlyingSyncPacket(false, false, false),
                                serverPlayer
                        );
                    }
                }
            }
        }
    }

    /**
     * 检查玩家位置是否暴露在雨中
     */
    private static boolean isPlayerExposedToRain(Level level, BlockPos pos) {
        // 1. 世界是否在下雨
        if (!level.isRaining()) {
            return false;
        }

        // 2. 当前生物群系是否会下雨（不是沙漠等）
        Biome biome = level.getBiome(pos).value();
        if (!biome.hasPrecipitation()) {
            return false;
        }

        // 3. 检查温度（太冷会下雪而不是雨）
        if (biome.getPrecipitationAt(pos) != Biome.Precipitation.RAIN) {
            return false;
        }

        // 4. 检查头顶是否有遮挡
        return level.canSeeSky(pos.above());
    }

    /**
     * 处理所有生物（非玩家）的水中浮力
     * 使用LivingTickEvent而不是LevelTickEvent，更高效
     */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();

        // 玩家在PlayerTick中处理
        if (entity instanceof Player) return;

        // 仅服务端处理
        if (entity.level().isClientSide()) return;

        // 检查是否有油浸效果
        if (!entity.hasEffect(ModMobEffects.OIL_SOAKED.get())) {
            return;
        }

        // 水中浮力
        if (entity.isInWater() || entity.isInWaterOrBubble()) {
            Vec3 motion = entity.getDeltaMovement();
            entity.setDeltaMovement(motion.x, motion.y + WATER_BUOYANCY, motion.z);
        }
    }
}
