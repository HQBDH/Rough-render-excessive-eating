package org.cutt_promix.hqbdh_user_defined.item;

import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.cutt_promix.hqbdh_user_defined.blockentity.BbqStickBlockEntity;
import org.cutt_promix.hqbdh_user_defined.client.renderer.BbqStickRenderer;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;
import org.cutt_promix.hqbdh_user_defined.util.SeasoningType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BbqStickItem extends Item {

    // ==================== NBT键常量 ====================
    public static final String SLOT_ITEMS_KEY = "BbqSlotItems";
    public static final String SEASONINGS_KEY = "BbqSeasonings";
    public static final int MAX_SLOTS = 5;

    // 各调味料的NBT键
    public static final String TAG_HAS_OIL = "HasOil";
    public static final String TAG_HAS_RED_OIL = "HasRedOil";
    public static final String TAG_HAS_CUMIN = "HasCumin";
    public static final String TAG_HAS_SOY_SAUCE = "HasSoySauce";
    public static final String TAG_HAS_CHILI_POWDER = "HasChiliPowder";
    // ★★★ 新增：铀调味料 NBT 键 ★★★
    public static final String TAG_HAS_URANIUM = "HasUranium";
    public static final String TAG_HAS_URANIUM_SHARD = "HasUraniumShard";

    private static final Logger LOGGER = LoggerFactory.getLogger(BbqStickItem.class);

    public BbqStickItem(Properties properties) {
        super(properties);
    }

    // ==================== BEWLR 渲染支持 ====================
    @Override
    public void initializeClient(@NotNull Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BbqStickRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new BbqStickRenderer();
                }
                return renderer;
            }
        });
    }

    // ==================== 方块放置逻辑 ====================
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (player == null) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        BlockPlaceContext placeContext = new BlockPlaceContext(context);
        BlockPos placePos = placeContext.getClickedPos();

        if (!placeContext.canPlace()) {
            return InteractionResult.FAIL;
        }

        BlockState stateToPlace = ModBlocks.BBQ_STICK_BLOCK.get().getStateForPlacement(placeContext);
        if (stateToPlace == null) {
            return InteractionResult.FAIL;
        }

        if (!stateToPlace.canSurvive(level, placePos)) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            level.setBlock(placePos, stateToPlace, 3);

            BlockEntity be = level.getBlockEntity(placePos);
            if (be instanceof BbqStickBlockEntity bbqStickBE) {
                bbqStickBE.loadFromItemStack(stack);
            }

            level.playSound(null, placePos, SoundEvents.WOOD_PLACE,
                    SoundSource.BLOCKS, 1.0f, 1.0f);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // ==================== 槽位物品 NBT 操作 ====================

    public static List<ItemStack> getSlotItems(ItemStack bbqStick) {
        List<ItemStack> items = new ArrayList<>();
        CompoundTag tag = bbqStick.getTag();
        if (tag != null && tag.contains(SLOT_ITEMS_KEY, Tag.TAG_LIST)) {
            ListTag listTag = tag.getList(SLOT_ITEMS_KEY, Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size() && i < MAX_SLOTS; i++) {
                CompoundTag itemTag = listTag.getCompound(i);
                if (!itemTag.isEmpty()) {
                    items.add(ItemStack.of(itemTag));
                } else {
                    items.add(ItemStack.EMPTY);
                }
            }
        }
        while (items.size() < MAX_SLOTS) {
            items.add(ItemStack.EMPTY);
        }
        return items;
    }

    public static void setSlotItems(ItemStack bbqStick, List<ItemStack> items) {
        CompoundTag tag = bbqStick.getOrCreateTag();
        ListTag listTag = new ListTag();
        for (int i = 0; i < MAX_SLOTS; i++) {
            CompoundTag itemTag = new CompoundTag();
            if (i < items.size() && !items.get(i).isEmpty()) {
                items.get(i).save(itemTag);
            }
            listTag.add(itemTag);
        }
        tag.put(SLOT_ITEMS_KEY, listTag);
    }

    public static void setSlotItem(ItemStack bbqStick, int slot, ItemStack item) {
        if (slot < 0 || slot >= MAX_SLOTS) return;
        List<ItemStack> items = getSlotItems(bbqStick);
        items.set(slot, item.copy());
        setSlotItems(bbqStick, items);
    }

    public static ItemStack getSlotItem(ItemStack bbqStick, int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return ItemStack.EMPTY;
        return getSlotItems(bbqStick).get(slot);
    }

    public static boolean hasAnyItem(ItemStack bbqStick) {
        for (ItemStack item : getSlotItems(bbqStick)) {
            if (!item.isEmpty()) return true;
        }
        return false;
    }

    public static int getItemCount(ItemStack bbqStick) {
        int count = 0;
        for (ItemStack item : getSlotItems(bbqStick)) {
            if (!item.isEmpty()) count++;
        }
        return count;
    }

    public static int getFirstEmptySlot(ItemStack bbqStick) {
        List<ItemStack> items = getSlotItems(bbqStick);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).isEmpty()) return i;
        }
        return -1;
    }

    public static int getLastFilledSlot(ItemStack bbqStick) {
        List<ItemStack> items = getSlotItems(bbqStick);
        for (int i = items.size() - 1; i >= 0; i--) {
            if (!items.get(i).isEmpty()) return i;
        }
        return -1;
    }

    // ==================== 调味料 NBT 操作 ====================

    /**
     * ★★★ 核心方法：SeasoningType → NBT键 映射 ★★★
     * 所有调味料的 NBT 读写都通过此方法统一获取键名
     */
    private static String getSeasoningNbtTag(SeasoningType type) {
        return switch (type) {
            case OIL -> TAG_HAS_OIL;
            case RED_OIL -> TAG_HAS_RED_OIL;
            case CUMIN -> TAG_HAS_CUMIN;
            case SOY_SAUCE -> TAG_HAS_SOY_SAUCE;
            case CHILI_POWDER -> TAG_HAS_CHILI_POWDER;
            case URANIUM -> TAG_HAS_URANIUM;
            case URANIUM_SHARD -> TAG_HAS_URANIUM_SHARD;
            default -> null;
        };
    }

    /**
     * ★★★ 所有需要遍历的调味料 NBT 键列表 ★★★
     * 新增调味料时只需在此添加一行
     */
    private static final SeasoningNbtMapping[] ALL_SEASONING_MAPPINGS = {
            new SeasoningNbtMapping(SeasoningType.OIL, TAG_HAS_OIL, "OilSoaked"),
            new SeasoningNbtMapping(SeasoningType.RED_OIL, TAG_HAS_RED_OIL, "RedOilSoaked"),
            new SeasoningNbtMapping(SeasoningType.CUMIN, TAG_HAS_CUMIN, "CuminSoaked"),
            new SeasoningNbtMapping(SeasoningType.SOY_SAUCE, TAG_HAS_SOY_SAUCE, "SoySauceSoaked"),
            new SeasoningNbtMapping(SeasoningType.CHILI_POWDER, TAG_HAS_CHILI_POWDER, "ChiliPowderSoaked"),
            // ★ 铀系列没有旧版兼容键，legacyTag 传 null
            new SeasoningNbtMapping(SeasoningType.URANIUM, TAG_HAS_URANIUM, null),
            new SeasoningNbtMapping(SeasoningType.URANIUM_SHARD, TAG_HAS_URANIUM_SHARD, null),
    };

    /**
     * 调味料 NBT 映射记录
     */
    private record SeasoningNbtMapping(SeasoningType type, String primaryTag, @Nullable String legacyTag) {
        boolean isPresent(CompoundTag tag) {
            if (tag.getBoolean(primaryTag)) return true;
            return legacyTag != null && tag.getBoolean(legacyTag);
        }
    }

    public static boolean hasSeasoning(ItemStack bbqStick, SeasoningType type) {
        if (type == SeasoningType.NONE || !bbqStick.hasTag()) return false;
        String nbtTag = getSeasoningNbtTag(type);
        if (nbtTag == null) return false;
        return bbqStick.getTag().getBoolean(nbtTag);
    }

    public static boolean addSeasoning(ItemStack bbqStick, SeasoningType type) {
        if (type == SeasoningType.NONE) return false;
        String nbtTag = getSeasoningNbtTag(type);
        if (nbtTag == null) return false;
        CompoundTag tag = bbqStick.getOrCreateTag();
        if (tag.getBoolean(nbtTag)) {
            return false;
        }
        tag.putBoolean(nbtTag, true);
        return true;
    }

    public static void removeSeasoning(ItemStack bbqStick, SeasoningType type) {
        if (type == SeasoningType.NONE || !bbqStick.hasTag()) return;
        String nbtTag = getSeasoningNbtTag(type);
        if (nbtTag == null) return;
        bbqStick.getTag().remove(nbtTag);
    }

    /**
     * ★★★ 重写：使用统一映射表检测是否有任何调味料 ★★★
     */
    public static boolean hasAnySeasoning(ItemStack bbqStick) {
        if (!bbqStick.hasTag()) return false;
        CompoundTag tag = bbqStick.getTag();
        for (SeasoningNbtMapping mapping : ALL_SEASONING_MAPPINGS) {
            if (mapping.isPresent(tag)) return true;
        }
        return false;
    }

    /**
     * ★★★ 重写：使用统一映射表获取所有已应用的调味料 ★★★
     */
    public static List<SeasoningType> getAppliedSeasonings(ItemStack bbqStick) {
        List<SeasoningType> seasonings = new ArrayList<>();
        if (!bbqStick.hasTag()) return seasonings;
        CompoundTag tag = bbqStick.getTag();
        for (SeasoningNbtMapping mapping : ALL_SEASONING_MAPPINGS) {
            if (mapping.isPresent(tag)) {
                seasonings.add(mapping.type());
            }
        }
        return seasonings;
    }

    /**
     * ★★★ 重写：使用统一映射表获取主要油光类型 ★★★
     * 优先级：铀碎片 > 铀 > 红油 > 普通油 > 酱油 > 其他
     */
    public static SeasoningType getPrimaryGlintType(ItemStack bbqStick) {
        if (!bbqStick.hasTag()) return SeasoningType.NONE;
        CompoundTag tag = bbqStick.getTag();
        // 反向动态油光优先级最高（视觉效果最突出）
        if (isSeasoningPresent(tag, SeasoningType.URANIUM_SHARD)) return SeasoningType.URANIUM_SHARD;
        if (isSeasoningPresent(tag, SeasoningType.URANIUM)) return SeasoningType.URANIUM;
        // 正向动态油光
        if (isSeasoningPresent(tag, SeasoningType.RED_OIL)) return SeasoningType.RED_OIL;
        if (isSeasoningPresent(tag, SeasoningType.OIL)) return SeasoningType.OIL;
        if (isSeasoningPresent(tag, SeasoningType.SOY_SAUCE)) return SeasoningType.SOY_SAUCE;
        return SeasoningType.NONE;
    }

    /**
     * 辅助方法：检测单个调味料是否存在（含旧版兼容）
     */
    private static boolean isSeasoningPresent(CompoundTag tag, SeasoningType type) {
        for (SeasoningNbtMapping mapping : ALL_SEASONING_MAPPINGS) {
            if (mapping.type() == type) {
                return mapping.isPresent(tag);
            }
        }
        return false;
    }

    /**
     * 检查是否应该渲染油光
     */
    public static boolean shouldRenderOilGlint(ItemStack bbqStick) {
        if (!bbqStick.hasTag()) return false;
        List<SeasoningType> seasonings = getAppliedSeasonings(bbqStick);
        for (SeasoningType type : seasonings) {
            if (type.hasGlint()) {
                return true;
            }
        }
        return false;
    }

    // ==================== 调试方法 ====================
    public static void debugPrintNBT(ItemStack bbqStick, String context) {
        if (bbqStick.isEmpty()) {
            LOGGER.info("  物品为空！");
            return;
        }
        if (!bbqStick.hasTag()) {
            LOGGER.info("  没有NBT标签！");
            return;
        }
        CompoundTag tag = bbqStick.getTag();
        LOGGER.info("  完整NBT: {}", tag.toString());
        LOGGER.info("  调味料状态:");
        for (SeasoningNbtMapping mapping : ALL_SEASONING_MAPPINGS) {
            LOGGER.info("    {}: {}", mapping.primaryTag(), mapping.isPresent(tag));
        }
        LOGGER.info("  槽位物品数量: {}", getItemCount(bbqStick));
        LOGGER.info("  shouldRenderOilGlint(): {}", shouldRenderOilGlint(bbqStick));
        LOGGER.info("  getPrimaryGlintType(): {}", getPrimaryGlintType(bbqStick));
        LOGGER.info("==========================================");
    }

    // ==================== 动态名称生成 ====================
    @Override
    public Component getName(ItemStack stack) {
        if (stack.hasCustomHoverName()) {
            return stack.getHoverName();
        }
        return generateDynamicName(stack);
    }

    private static class ItemNameCount {
        final MutableComponent displayName;
        int count;
        ItemNameCount(MutableComponent displayName) {
            this.displayName = displayName;
            this.count = 0;
        }
        void increment() {
            this.count++;
        }
    }

    public static Component generateDynamicName(ItemStack bbqStick) {
        List<ItemStack> items = getSlotItems(bbqStick);
        List<SeasoningType> seasonings = getAppliedSeasonings(bbqStick);
        int itemCount = getItemCount(bbqStick);

        if (itemCount == 0) {
            return Component.translatable("item.hqbdh_user_defined.bbq_stick.empty");
        }

        MutableComponent name = Component.empty();

        if (!seasonings.isEmpty()) {
            SeasoningType primarySeasoning = getPrimarySeasoningForName(seasonings);
            if (primarySeasoning != SeasoningType.NONE) {
                name.append(Component.translatable(
                        "seasoning.hqbdh_user_defined." + primarySeasoning.getName()));
            }
        }

        Map<String, ItemNameCount> itemTypeMap = new java.util.LinkedHashMap<>();
        for (ItemStack slotItem : items) {
            if (slotItem.isEmpty()) continue;
            String registryKey = net.minecraftforge.registries.ForgeRegistries.ITEMS
                    .getKey(slotItem.getItem()).toString();
            itemTypeMap.computeIfAbsent(registryKey,
                            k -> new ItemNameCount(slotItem.getHoverName().copy()))
                    .increment();
        }

        List<ItemNameCount> sorted = itemTypeMap.values().stream()
                .sorted((a, b) -> Integer.compare(b.count, a.count))
                .toList();

        for (ItemNameCount entry : sorted) {
            name.append(entry.displayName);
        }

        name.append(Component.translatable("item.hqbdh_user_defined.bbq_stick.suffix"));
        return name;
    }

    /**
     * ★★★ 更新名称用调味料优先级：加入铀 ★★★
     */
    private static SeasoningType getPrimarySeasoningForName(List<SeasoningType> seasonings) {
        if (seasonings.contains(SeasoningType.URANIUM)) return SeasoningType.URANIUM;
        if (seasonings.contains(SeasoningType.URANIUM_SHARD)) return SeasoningType.URANIUM_SHARD;
        if (seasonings.contains(SeasoningType.RED_OIL)) return SeasoningType.RED_OIL;
        if (seasonings.contains(SeasoningType.CUMIN)) return SeasoningType.CUMIN;
        if (seasonings.contains(SeasoningType.OIL)) return SeasoningType.OIL;
        if (seasonings.contains(SeasoningType.CHILI_POWDER)) return SeasoningType.CHILI_POWDER;
        if (seasonings.contains(SeasoningType.SOY_SAUCE)) return SeasoningType.SOY_SAUCE;
        return SeasoningType.NONE;
    }

    // ==================== 食物系统 ====================
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hasAnyItem(stack)) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            applyFoodEffects(stack, player);
            stack.shrink(1);
        }
        return stack;
    }

    private void applyFoodEffects(ItemStack bbqStick, Player player) {
        List<ItemStack> slotItems = getSlotItems(bbqStick);
        List<SeasoningType> seasonings = getAppliedSeasonings(bbqStick);

        float totalNutrition = 0;
        float totalSaturation = 0;
        List<MobEffectInstance> allEffects = new ArrayList<>();
        boolean hasAnyFood = false;

        for (ItemStack slotItem : slotItems) {
            if (slotItem.isEmpty()) continue;
            FoodProperties food = slotItem.getItem().getFoodProperties();
            if (food != null) {
                hasAnyFood = true;
                totalNutrition += food.getNutrition();
                totalSaturation += food.getSaturationModifier();
                for (var effectPair : food.getEffects()) {
                    if (effectPair.getFirst() != null &&
                            player.level().getRandom().nextFloat() < effectPair.getSecond()) {
                        allEffects.add(new MobEffectInstance(effectPair.getFirst()));
                    }
                }
            } else {
                totalNutrition += 0.1f;
                totalSaturation += 0.1f;
            }
        }

        float seasoningBonus = calculateSeasoningBonus(seasonings);
        totalNutrition *= (1.0f + seasoningBonus);
        totalSaturation *= (1.0f + seasoningBonus);

        if (!hasAnyFood && getItemCount(bbqStick) == 0) {
            totalNutrition = 0.5f;
            totalSaturation = 0.1f;
        }

        player.getFoodData().eat((int) Math.ceil(totalNutrition), totalSaturation);
        for (MobEffectInstance effect : allEffects) {
            player.addEffect(new MobEffectInstance(effect));
        }
    }

    /**
     * ★★★ 更新调味料加成：加入铀 ★★★
     */
    private float calculateSeasoningBonus(List<SeasoningType> seasonings) {
        float bonus = 0;
        for (SeasoningType type : seasonings) {
            bonus += switch (type) {
                case OIL -> 0.1f;
                case RED_OIL -> 0.15f;
                case CUMIN -> 0.2f;
                case SOY_SAUCE -> 0.1f;
                case CHILI_POWDER -> 0.15f;
                case URANIUM -> 0.25f;        // 铀：高加成（有辐射风险的美味）
                case URANIUM_SHARD -> 0.2f;    // 铀碎片
                default -> 0;
            };
        }
        return Math.min(bonus, 0.5f);
    }

    // ==================== 工具提示 ====================
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        List<ItemStack> items = getSlotItems(stack);
        int itemCount = 0;
        for (int i = 0; i < items.size(); i++) {
            ItemStack slotItem = items.get(i);
            if (!slotItem.isEmpty()) {
                itemCount++;
                tooltip.add(Component.literal("  槽位" + (i + 1) + ": ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(slotItem.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
            }
        }

        if (itemCount == 0) {
            tooltip.add(Component.literal("  空烧烤签").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.literal("  共 " + itemCount + " 个物品").withStyle(ChatFormatting.YELLOW));
        }

        List<SeasoningType> seasonings = getAppliedSeasonings(stack);
        if (!seasonings.isEmpty()) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("  调味料:").withStyle(ChatFormatting.GOLD));
            for (SeasoningType type : seasonings) {
                String displayName = getSeasoningDisplayName(type);
                ChatFormatting color = getSeasoningColor(type);
                tooltip.add(Component.literal("    ✦ " + displayName).withStyle(color));
            }
        }

        float nutrition = calculateNutrition(stack);
        float bonus = calculateSeasoningBonus(seasonings);
        if (bonus > 0) {
            tooltip.add(Component.literal("  饱食度: " + String.format("%.1f", nutrition) +
                    " (+" + String.format("%.0f", bonus * 100) + "%)").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal("  饱食度: " + String.format("%.1f", nutrition))
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    /**
     * ★★★ 更新显示名称：加入铀 ★★★
     */
    private String getSeasoningDisplayName(SeasoningType type) {
        return switch (type) {
            case OIL -> "香油";
            case RED_OIL -> "红油";
            case CUMIN -> "孜然";
            case SOY_SAUCE -> "酱油";
            case CHILI_POWDER -> "辣椒粉";
            case URANIUM -> "铀";
            case URANIUM_SHARD -> "铀碎片";
            default -> type.getName();
        };
    }

    /**
     * ★★★ 更新颜色：加入铀（绿色荧光）★★★
     */
    private ChatFormatting getSeasoningColor(SeasoningType type) {
        return switch (type) {
            case OIL -> ChatFormatting.YELLOW;
            case RED_OIL -> ChatFormatting.RED;
            case CUMIN -> ChatFormatting.GOLD;
            case SOY_SAUCE -> ChatFormatting.DARK_RED;
            case CHILI_POWDER -> ChatFormatting.DARK_RED;
            case URANIUM -> ChatFormatting.GREEN;
            case URANIUM_SHARD -> ChatFormatting.DARK_GREEN;
            default -> ChatFormatting.GRAY;
        };
    }

    private float calculateNutrition(ItemStack bbqStick) {
        float total = 0;
        for (ItemStack item : getSlotItems(bbqStick)) {
            if (item.isEmpty()) continue;
            FoodProperties food = item.getItem().getFoodProperties();
            if (food != null) {
                total += food.getNutrition();
            } else {
                total += 0.1f;
            }
        }
        List<SeasoningType> seasonings = getAppliedSeasonings(bbqStick);
        float bonus = calculateSeasoningBonus(seasonings);
        total *= (1.0f + bonus);
        return total > 0 ? total : 0.5f;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }
}