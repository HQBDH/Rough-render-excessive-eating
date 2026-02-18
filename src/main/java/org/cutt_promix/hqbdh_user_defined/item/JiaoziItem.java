package org.cutt_promix.hqbdh_user_defined.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 饺子物品 - 纯物品（不可放置为方块）
 *
 * 生饺子：放入火锅栈中，由火锅的烹饪系统特殊处理
 * 熟饺子：可食用
 *
 * NBT结构：
 *   InnerItem: 内部物品的完整NBT
 *   Cooked: 是否已烹饪
 *   HasCampfireRecipe: 内部物品是否有营火配方
 *   CookedResultItem: 营火配方结果物品NBT
 */
public class JiaoziItem extends Item {

    public JiaoziItem(Properties properties) {
        super(properties);
    }

    // ========== 名称动态生成 ==========

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("InnerItem")) {
            return Component.translatable(this.getDescriptionId(stack));
        }

        ItemStack innerItem = ItemStack.of(tag.getCompound("InnerItem"));
        boolean cooked = tag.getBoolean("Cooked");
        boolean hasCampfireRecipe = tag.getBoolean("HasCampfireRecipe");

        Component innerName = innerItem.getHoverName();

        if (!cooked) {
            // 生饺子: "xxx生饺子"
            return Component.translatable("item.hqbdh_user_defined.jiaozi.raw", innerName);
        } else {
            if (hasCampfireRecipe) {
                if (tag.contains("CookedResultItem")) {
                    ItemStack cookedResult = ItemStack.of(tag.getCompound("CookedResultItem"));
                    Component cookedName = cookedResult.getHoverName();
                    return Component.translatable("item.hqbdh_user_defined.jiaozi.cooked_recipe", cookedName);
                }
                return Component.translatable("item.hqbdh_user_defined.jiaozi.cooked_recipe", innerName);
            } else {
                return Component.translatable("item.hqbdh_user_defined.jiaozi.cooked_no_recipe", innerName);
            }
        }
    }

    // ========== Tooltip ==========

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("InnerItem")) {
            ItemStack innerItem = ItemStack.of(tag.getCompound("InnerItem"));
            boolean cooked = tag.getBoolean("Cooked");

            tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.jiaozi.inner",
                    innerItem.getHoverName()).withStyle(ChatFormatting.GRAY));

            if (cooked) {
                tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.jiaozi.cooked")
                        .withStyle(ChatFormatting.GREEN));
            } else {
                tooltip.add(Component.translatable("tooltip.hqbdh_user_defined.jiaozi.raw")
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    // ========== 食用逻辑 ==========
    // 不覆写 isEdible()，完全自己控制

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        if (isCooked(stack)) {
            return UseAnim.EAT;
        }
        return UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        if (isCooked(stack)) {
            return 32;
        }
        return 0;
    }

    /**
     * 右键使用：熟饺子可食用，生饺子什么都不做
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (isCooked(stack) && player.canEat(false)) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        return InteractionResultHolder.pass(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!isCooked(stack)) {
            return stack;
        }

        if (entity instanceof Player player) {
            int nutrition = calculateNutrition(stack);
            float saturation = calculateSaturation(stack);
            player.getFoodData().eat(nutrition, saturation);
        }

        stack.shrink(1);
        return stack;
    }

    // ========== 工具方法 ==========

    public static boolean isCooked(ItemStack stack) {
        if (!(stack.getItem() instanceof JiaoziItem)) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("Cooked");
    }

    public static boolean isJiaozi(ItemStack stack) {
        return stack.getItem() instanceof JiaoziItem;
    }

    /**
     * 获取饺子内部包裹的物品
     */
    public static ItemStack getInnerItem(ItemStack jiaoziStack) {
        CompoundTag tag = jiaoziStack.getTag();
        if (tag != null && tag.contains("InnerItem")) {
            return ItemStack.of(tag.getCompound("InnerItem"));
        }
        return ItemStack.EMPTY;
    }

    /**
     * 计算饱食度：
     * 内部物品无饱食度 → 0.5 + 3.5 = 4
     * 内部物品有饱食度 → 内部饱食度 + 3.5
     */
    public static int calculateNutrition(ItemStack jiaoziStack) {
        CompoundTag tag = jiaoziStack.getTag();
        if (tag == null) return 4;

        ItemStack innerItem = tag.contains("InnerItem") ? ItemStack.of(tag.getCompound("InnerItem")) : ItemStack.EMPTY;

        ItemStack itemForCalc = innerItem;
        if (tag.getBoolean("HasCampfireRecipe") && tag.contains("CookedResultItem")) {
            itemForCalc = ItemStack.of(tag.getCompound("CookedResultItem"));
        }

        float baseNutrition = 0.5f;
        if (!itemForCalc.isEmpty() && itemForCalc.getItem().isEdible()) {
            FoodProperties food = itemForCalc.getItem().getFoodProperties();
            if (food != null) {
                baseNutrition = food.getNutrition();
            }
        }

        return Math.round(baseNutrition + 3.5f);
    }

    /**
     * 计算饱和度修正
     */
    public static float calculateSaturation(ItemStack jiaoziStack) {
        CompoundTag tag = jiaoziStack.getTag();
        if (tag == null) return 0.6f;

        ItemStack innerItem = tag.contains("InnerItem") ? ItemStack.of(tag.getCompound("InnerItem")) : ItemStack.EMPTY;

        ItemStack itemForCalc = innerItem;
        if (tag.getBoolean("HasCampfireRecipe") && tag.contains("CookedResultItem")) {
            itemForCalc = ItemStack.of(tag.getCompound("CookedResultItem"));
        }

        if (!itemForCalc.isEmpty() && itemForCalc.getItem().isEdible()) {
            FoodProperties food = itemForCalc.getItem().getFoodProperties();
            if (food != null) {
                return food.getSaturationModifier();
            }
        }

        return 0.6f;
    }

    // ========== 工厂方法 ==========

    /**
     * 创建一个生饺子ItemStack
     */
    public static ItemStack createRawJiaozi(ItemStack innerItem) {
        ItemStack jiaozi = new ItemStack(ModItems.JIAOZI.get());
        CompoundTag tag = jiaozi.getOrCreateTag();

        CompoundTag innerTag = new CompoundTag();
        innerItem.copy().save(innerTag);
        tag.put("InnerItem", innerTag);
        tag.putBoolean("Cooked", false);

        return jiaozi;
    }

    /**
     * 将生饺子烹饪为熟饺子（就地修改NBT）
     * 由火锅烹饪系统调用
     *
     * @param jiaoziStack 生饺子
     * @param level       世界（用于查配方）
     * @return 熟饺子（同一个ItemStack，NBT已修改）
     */
    public static ItemStack cookJiaozi(ItemStack jiaoziStack, Level level) {
        if (!isJiaozi(jiaoziStack)) return jiaoziStack;
        if (isCooked(jiaoziStack)) return jiaoziStack;

        CompoundTag tag = jiaoziStack.getOrCreateTag();
        tag.putBoolean("Cooked", true);

        // 获取内部物品，查营火配方
        ItemStack innerItem = getInnerItem(jiaoziStack);
        if (!innerItem.isEmpty() && level != null) {
            var recipe = org.cutt_promix.hqbdh_user_defined.util.CampfireCookingHelper
                    .getCampfireRecipe(level, innerItem);
            if (recipe.isPresent()) {
                tag.putBoolean("HasCampfireRecipe", true);
                ItemStack resultItem = recipe.get().getResultItem(level.registryAccess()).copy();
                CompoundTag resultTag = new CompoundTag();
                resultItem.save(resultTag);
                tag.put("CookedResultItem", resultTag);
            } else {
                tag.putBoolean("HasCampfireRecipe", false);
            }
        }

        return jiaoziStack;
    }

    /**
     * 获取饺子的烹饪时间（tick）
     * 基于内部物品的营火配方烹饪时间
     * 无配方则默认100tick（5秒）
     */
    public static int getCookTime(ItemStack jiaoziStack, Level level) {
        ItemStack innerItem = getInnerItem(jiaoziStack);
        if (!innerItem.isEmpty() && level != null) {
            var recipe = org.cutt_promix.hqbdh_user_defined.util.CampfireCookingHelper
                    .getCampfireRecipe(level, innerItem);
            if (recipe.isPresent()) {
                int time = recipe.get().getCookingTime();
                return time > 0 ? time : 100;
            }
        }
        return 100; // 默认5秒
    }
}