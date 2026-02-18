package org.cutt_promix.hqbdh_user_defined.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.config.ModConfigHandler;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.cutt_promix.hqbdh_user_defined.sound.FoodSoundManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 食用事件处理器（客户端）
 * 监听玩家食用食物并播放对应音乐
 *
 * 【关键】只在客户端运行，每个玩家只能听到自己的音乐
 *
 * 查找优先级: 外部自定义 > 模组内置
 */
@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, value = Dist.CLIENT)
public class FoodSoundEventHandler {

    /**
     * 当玩家完成食用物品时触发
     */
    @SubscribeEvent
    public static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Player player)) return;

        // 只在客户端处理
        if (!player.level().isClientSide()) return;

        // 检查配置是否启用
        if (!ModConfigHandler.isFoodMusicEnabled()) return;

        ItemStack usedItem = event.getItem();

        // 检查是否是烧烤签
        if (usedItem.getItem() == ModItems.BBQ_STICK.get()) {
            handleBbqStickSound(player, usedItem);
        } else {
            // 普通食物：播放对应音乐
            if (!usedItem.isEmpty() && usedItem.getItem().isEdible()) {
                FoodSoundManager.playFoodSoundClient(player, usedItem);
            }
        }
    }

    /**
     * 处理烧烤签的音乐播放
     */
    private static void handleBbqStickSound(Player player, ItemStack bbqStick) {
        List<ItemStack> slotItems = BbqStickItem.getSlotItems(bbqStick);

        Set<String> playedSounds = new HashSet<>();

        for (ItemStack slotItem : slotItems) {
            if (slotItem.isEmpty()) continue;

            SoundEvent sound = FoodSoundManager.getSoundForItem(slotItem);
            if (sound == null) continue;

            ResourceLocation soundId = sound.getLocation();
            String soundKey = soundId.toString();

            if (playedSounds.contains(soundKey)) {
                continue;
            }

            playedSounds.add(soundKey);
            FoodSoundManager.playFoodSoundClient(player, slotItem);
        }
    }
}