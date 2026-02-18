package org.cutt_promix.hqbdh_user_defined.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class SmeltingStationItem extends BlockItem {

    // 护甲属性
    private static final int ARMOR_VALUE = 2;

    // 护甲属性UUID（用于属性修改器）
    private static final UUID ARMOR_UUID = UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E");

    public SmeltingStationItem(Block block, Properties properties) {
        super(block, properties
                .food(new FoodProperties.Builder()
                        .nutrition(1)           // 半格饱食度 = 1点营养值
                        .saturationMod(0.1f)    // 低饱和度
                        .fast()                 // 快速食用
                        .alwaysEat()            // 可以随时食用
                        .build())
        );
    }

    // ========== 食物功能 ==========

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            // 创建带有特殊NBT的头盔物品
            ItemStack helmetStack = new ItemStack(ModItems.SMELTING_STATION.get());

            // 添加特殊NBT标记
            CompoundTag tag = helmetStack.getOrCreateTag();

            // 添加食物效果NBT（用于组合食物系统）
            ListTag effectsList = new ListTag();
            effectsList.add(StringTag.valueOf(Hqbdh_user_defined.SMELTING_STATION_EFFECT));
            tag.put(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY, effectsList);

            // 标记这是通过食用获得的
            tag.putBoolean("FromEating", true);

            // 获取玩家当前头盔
            ItemStack currentHelmet = player.getItemBySlot(EquipmentSlot.HEAD);

            // 如果头盔槽有物品，尝试放入背包或掉落
            if (!currentHelmet.isEmpty()) {
                if (!player.getInventory().add(currentHelmet)) {
                    player.drop(currentHelmet, false);
                }
            }

            // 穿戴新头盔
            player.setItemSlot(EquipmentSlot.HEAD, helmetStack);
        }

        // 消耗物品
        if (entity instanceof Player player && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 16; // 快速食用时间（正常是32）
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    // ========== 头盔功能 ==========

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return armorType == EquipmentSlot.HEAD;
    }

    @Nullable
    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.HEAD;
    }

    // 右键穿戴功能
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 如果玩家蹲下，尝试穿戴为头盔
        if (player.isShiftKeyDown()) {
            ItemStack currentHelmet = player.getItemBySlot(EquipmentSlot.HEAD);

            if (currentHelmet.isEmpty()) {
                player.setItemSlot(EquipmentSlot.HEAD, stack.copy());
                stack.shrink(1);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            } else {
                // 交换头盔
                player.setItemSlot(EquipmentSlot.HEAD, stack.copy());
                player.setItemInHand(hand, currentHelmet);
                return InteractionResultHolder.sidedSuccess(currentHelmet, level.isClientSide());
            }
        }

        // 否则尝试作为食物使用或放置方块
        if (player.canEat(true)) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        // 默认行为：放置方块
        return super.use(level, player, hand);
    }

    // 护甲值
    public int getDefense() {
        return ARMOR_VALUE;
    }

    // 装备音效
    @Nullable
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    // ========== 工具提示 ==========

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.smelting_station.helmet")
                .withStyle(style -> style.withColor(0xAAAAAA)));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.smelting_station.food")
                .withStyle(style -> style.withColor(0xFFAA00)));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.smelting_station.armor", ARMOR_VALUE)
                .withStyle(style -> style.withColor(0x55FFFF)));
        tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.smelting_station.light")
                .withStyle(style -> style.withColor(0xFFFF55)));

        // 显示特殊NBT信息
        if (stack.hasTag() && stack.getTag().contains(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY)) {
            tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.has_food_effect")
                    .withStyle(style -> style.withColor(0xFF55FF)));
        }
    }

    // ========== 静态工具方法 ==========

    /**
     * 为物品添加食物效果NBT
     */
    public static ItemStack addFoodEffect(ItemStack stack, String effectId) {
        CompoundTag tag = stack.getOrCreateTag();
        ListTag effectsList;

        if (tag.contains(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY)) {
            effectsList = tag.getList(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY, 8); // 8 = String tag
        } else {
            effectsList = new ListTag();
        }

        // 检查是否已存在
        boolean exists = false;
        for (int i = 0; i < effectsList.size(); i++) {
            if (effectsList.getString(i).equals(effectId)) {
                exists = true;
                break;
            }
        }

        if (!exists) {
            effectsList.add(StringTag.valueOf(effectId));
        }

        tag.put(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY, effectsList);
        return stack;
    }

    /**
     * 检查物品是否有特定食物效果
     */
    public static boolean hasFoodEffect(ItemStack stack, String effectId) {
        if (!stack.hasTag()) return false;
        CompoundTag tag = stack.getTag();
        if (!tag.contains(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY)) return false;

        ListTag effectsList = tag.getList(Hqbdh_user_defined.FOOD_EFFECT_NBT_KEY, 8);
        for (int i = 0; i < effectsList.size(); i++) {
            if (effectsList.getString(i).equals(effectId)) {
                return true;
            }
        }
        return false;
    }
}
