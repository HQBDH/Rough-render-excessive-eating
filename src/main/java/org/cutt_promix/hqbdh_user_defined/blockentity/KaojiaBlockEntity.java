package org.cutt_promix.hqbdh_user_defined.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.cutt_promix.hqbdh_user_defined.util.CampfireCookingHelper;
import org.cutt_promix.hqbdh_user_defined.util.SeasoningType;
import org.cutt_promix.hqbdh_user_defined.util.SkewerNamingUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 烤架方块实体
 * 支持物品烹饪、调味料系统、动态命名
 */
public class
KaojiaBlockEntity extends BlockEntity {

    // ==================== 常量 ====================
    public static final int MAX_SLOTS = 5;

    // ==================== 基础数据 ====================
    private ItemStack displayItem = ItemStack.EMPTY;
    private Direction itemDirection = Direction.NORTH;

    // ==================== 烹饪数据 ====================
    /** 是否正在烹饪 */
    private boolean isCooking = false;
    /** 各槽位的烹饪进度 (BBQ签子用) */
    private int[] cookingProgress = new int[MAX_SLOTS];
    /** 各槽位的烹饪总时间 */
    private int[] cookingTotalTime = new int[MAX_SLOTS];
    /** 各槽位是否已完成烹饪 */
    private boolean[] slotCooked = new boolean[MAX_SLOTS];
    /** 普通物品烹饪进度 */
    private int normalCookingProgress = 0;
    private int normalCookingTotalTime = 0;

    // ==================== 调味料数据 ====================
    /** 已应用的调味料集合 */
    private Set<SeasoningType> appliedSeasonings = new HashSet<>();

    public KaojiaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KAOJIA_ZONG.get(), pos, state);
    }

    // ==================== 物品操作 ====================

    public ItemStack getDisplayItem() {
        return displayItem;
    }

    public Direction getItemDirection() {
        return itemDirection;
    }

    public void setDisplayItem(ItemStack stack, Direction direction) {
        this.displayItem = stack.copy();
        this.itemDirection = direction;

        // 重置烹饪状态
        resetCookingState();

        // 检查并初始化烹饪
        if (!stack.isEmpty() && level != null && !level.isClientSide()) {
            initializeCooking();
        }

        setChanged();
        syncToClient();
    }

    /**
     * 取出物品时调用
     */
    public ItemStack takeDisplayItem() {
        if (displayItem.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack result = displayItem.copy();

        // 如果是BBQ签子，更新名称
        if (result.getItem() == ModItems.BBQ_STICK.get()) {
            updateSkewerName(result);
        }

        displayItem = ItemStack.EMPTY;
        resetCookingState();
        setChanged();
        syncToClient();

        return result;
    }

    // ==================== 烹饪逻辑 ====================

    /**
     * 初始化烹饪
     */
    private void initializeCooking() {
        if (level == null) return;

        if (displayItem.getItem() == ModItems.BBQ_STICK.get()) {
            // BBQ签子：检查每个槽位
            List<ItemStack> slotItems = BbqStickItem.getSlotItems(displayItem);
            boolean hasAnyCookable = false;

            for (int i = 0; i < Math.min(slotItems.size(), MAX_SLOTS); i++) {
                ItemStack slotItem = slotItems.get(i);
                if (!slotItem.isEmpty() && CampfireCookingHelper.hasCampfireRecipe(level, slotItem)) {
                    cookingTotalTime[i] = CampfireCookingHelper.getCookingTime(level, slotItem);
                    cookingProgress[i] = 0;
                    slotCooked[i] = false;
                    hasAnyCookable = true;
                } else {
                    cookingTotalTime[i] = 0;
                    cookingProgress[i] = 0;
                    slotCooked[i] = slotItem.isEmpty(); // 空槽位视为已完成
                }
            }
            isCooking = hasAnyCookable;
        } else {
            // 普通物品：检查是否有营火配方
            if (CampfireCookingHelper.hasCampfireRecipe(level, displayItem)) {
                normalCookingTotalTime = CampfireCookingHelper.getCookingTime(level, displayItem);
                normalCookingProgress = 0;
                isCooking = true;
            }
        }
    }

    /**
     * 重置烹饪状态
     */
    private void resetCookingState() {
        isCooking = false;
        for (int i = 0; i < MAX_SLOTS; i++) {
            cookingProgress[i] = 0;
            cookingTotalTime[i] = 0;
            slotCooked[i] = false;
        }
        normalCookingProgress = 0;
        normalCookingTotalTime = 0;
        appliedSeasonings.clear();
    }

    /**
     * 服务端tick - 处理烹饪
     */
    public void serverTick() {
        if (level == null || level.isClientSide() || displayItem.isEmpty()) {
            return;
        }

        if (!isCooking) {
            return;
        }

        boolean changed = false;

        if (displayItem.getItem() == ModItems.BBQ_STICK.get()) {
            // BBQ签子烹饪
            changed = tickBbqStickCooking();
        } else {
            // 普通物品烹饪
            changed = tickNormalCooking();
        }

        if (changed) {
            setChanged();
            syncToClient();
        }
    }

    /**
     * BBQ签子烹饪tick
     */
    private boolean tickBbqStickCooking() {
        List<ItemStack> slotItems = BbqStickItem.getSlotItems(displayItem);
        boolean anyChanged = false;
        boolean stillCooking = false;

        for (int i = 0; i < Math.min(slotItems.size(), MAX_SLOTS); i++) {
            // 跳过已完成或无配方的槽位
            if (slotCooked[i] || cookingTotalTime[i] <= 0) {
                continue;
            }

            ItemStack slotItem = slotItems.get(i);
            if (slotItem.isEmpty()) {
                slotCooked[i] = true;
                continue;
            }

            cookingProgress[i]++;
            stillCooking = true;

            if (cookingProgress[i] >= cookingTotalTime[i]) {
                // 槽位烹饪完成
                ItemStack result = CampfireCookingHelper.getCookingResult(level, slotItem);
                if (!result.isEmpty()) {
                    // 保留原物品的调味料NBT
                    if (slotItem.hasTag()) {
                        CompoundTag oldTag = slotItem.getTag();
                        CompoundTag newTag = result.getOrCreateTag();
                        for (SeasoningType type : SeasoningType.values()) {
                            if (type.getNbtTag() != null && oldTag.getBoolean(type.getNbtTag())) {
                                newTag.putBoolean(type.getNbtTag(), true);
                            }
                        }
                    }
                    slotItems.set(i, result);
                    anyChanged = true;
                }
                slotCooked[i] = true;
            }
        }

        if (anyChanged) {
            // 更新签子物品
            BbqStickItem.setSlotItems(displayItem, slotItems);
            // 应用调味料NBT到签子
            applySeasoningsToItem(displayItem);
        }

        // 检查是否所有槽位都完成了
        boolean allDone = true;
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (cookingTotalTime[i] > 0 && !slotCooked[i]) {
                allDone = false;
                break;
            }
        }

        if (allDone) {
            isCooking = false;
        }

        return anyChanged || stillCooking;
    }

    /**
     * 普通物品烹饪tick
     */
    private boolean tickNormalCooking() {
        if (normalCookingTotalTime <= 0 || normalCookingProgress >= normalCookingTotalTime) {
            isCooking = false;
            return false;
        }

        normalCookingProgress++;

        if (normalCookingProgress >= normalCookingTotalTime) {
            // 烹饪完成
            ItemStack result = CampfireCookingHelper.getCookingResult(level, displayItem);
            if (!result.isEmpty()) {
                // 保留调味料NBT
                applySeasoningsToItem(result);
                displayItem = result;
                isCooking = false;
                return true;
            }
        }
        return true;
    }

    // ==================== 调味料系统 ====================

    /**
     * 应用调味料
     * @return 是否成功应用
     */
    public boolean applySeasoning(SeasoningType seasoning) {
        if (seasoning == SeasoningType.NONE || displayItem.isEmpty()) {
            return false;
        }

        // 检查是否已应用
        if (appliedSeasonings.contains(seasoning)) {
            return false;
        }

        appliedSeasonings.add(seasoning);

        // ★★★ 直接对 BBQ 签子使用专用方法 ★★★
        if (displayItem.getItem() == ModItems.BBQ_STICK.get()) {
            BbqStickItem.addSeasoning(displayItem, seasoning);

            // 也给槽位物品加上
            List<ItemStack> slotItems = BbqStickItem.getSlotItems(displayItem);
            for (ItemStack slotItem : slotItems) {
                if (!slotItem.isEmpty()) {
                    CompoundTag tag = slotItem.getOrCreateTag();
                    if (seasoning.getNbtTag() != null) {
                        tag.putBoolean(seasoning.getNbtTag(), true);
                    }
                }
            }
            BbqStickItem.setSlotItems(displayItem, slotItems);
        } else {
            // 其他物品
            applySeasoningsToItem(displayItem);
        }

        setChanged();
        syncToClient();
        return true;
    }

    /**
     * 将调味料应用到物品NBT
     */
    private void applySeasoningsToItem(ItemStack stack) {
        if (stack.isEmpty()) return;

        // ★ 对 BBQ 签子，使用 BbqStickItem.addSeasoning() 确保一致性
        if (stack.getItem() == ModItems.BBQ_STICK.get()) {
            for (SeasoningType seasoning : appliedSeasonings) {
                if (seasoning != SeasoningType.NONE) {
                    BbqStickItem.addSeasoning(stack, seasoning);
                }
            }
        } else {
            // 其他物品使用通用方式
            CompoundTag tag = stack.getOrCreateTag();
            for (SeasoningType seasoning : appliedSeasonings) {
                if (seasoning.getNbtTag() != null) {
                    tag.putBoolean(seasoning.getNbtTag(), true);
                }
            }
        }
    }

    /**
     * 更新签子名称
     */
    private void updateSkewerName(ItemStack stack) {
        if (stack.getItem() != ModItems.BBQ_STICK.get()) return;

        List<ItemStack> slotItems = BbqStickItem.getSlotItems(stack);
        net.minecraft.network.chat.Component name = SkewerNamingUtil.generateSkewerName(slotItems);
        stack.setHoverName(name);
    }

    /**
     * 获取已应用的调味料
     */
    public Set<SeasoningType> getAppliedSeasonings() {
        return new HashSet<>(appliedSeasonings);
    }

    /**
     * 检查是否有调味料
     */
    public boolean hasAnySeasoning() {
        return !appliedSeasonings.isEmpty();
    }

    /**
     * 检查是否有特定调味料
     */
    public boolean hasSeasoning(SeasoningType type) {
        return appliedSeasonings.contains(type);
    }

    // ==================== 烹饪进度获取 ====================

    public boolean isCooking() {
        return isCooking;
    }

    public int getSlotCookingProgress(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return 0;
        return cookingProgress[slot];
    }

    public int getSlotCookingTotalTime(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return 0;
        return cookingTotalTime[slot];
    }

    public float getSlotCookingPercent(int slot) {
        int total = getSlotCookingTotalTime(slot);
        if (total <= 0) return 0;
        return (float) getSlotCookingProgress(slot) / total;
    }

    public boolean isSlotCooked(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return false;
        return slotCooked[slot];
    }

    public int getNormalCookingProgress() {
        return normalCookingProgress;
    }

    public int getNormalCookingTotalTime() {
        return normalCookingTotalTime;
    }

    public float getNormalCookingPercent() {
        if (normalCookingTotalTime <= 0) return 0;
        return (float) normalCookingProgress / normalCookingTotalTime;
    }

    // ==================== 数据同步 ====================

    private void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        // 基础数据
        tag.put("DisplayItem", displayItem.save(new CompoundTag()));
        tag.putInt("ItemDirection", itemDirection.get2DDataValue());

        // 烹饪数据
        tag.putBoolean("IsCooking", isCooking);
        tag.putIntArray("CookingProgress", cookingProgress);
        tag.putIntArray("CookingTotalTime", cookingTotalTime);

        // 保存slotCooked为byte数组
        byte[] cookedBytes = new byte[MAX_SLOTS];
        for (int i = 0; i < MAX_SLOTS; i++) {
            cookedBytes[i] = (byte) (slotCooked[i] ? 1 : 0);
        }
        tag.putByteArray("SlotCooked", cookedBytes);

        tag.putInt("NormalCookingProgress", normalCookingProgress);
        tag.putInt("NormalCookingTotalTime", normalCookingTotalTime);

        // 调味料数据
        ListTag seasoningList = new ListTag();
        for (SeasoningType seasoning : appliedSeasonings) {
            CompoundTag seasoningTag = new CompoundTag();
            seasoningTag.putString("Type", seasoning.name());
            seasoningList.add(seasoningTag);
        }
        tag.put("AppliedSeasonings", seasoningList);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        // 基础数据
        displayItem = ItemStack.of(tag.getCompound("DisplayItem"));
        int dirValue = tag.getInt("ItemDirection");
        itemDirection = Direction.from2DDataValue(dirValue);
        if (itemDirection == null) {
            itemDirection = Direction.NORTH;
        }

        // 烹饪数据
        isCooking = tag.getBoolean("IsCooking");
        int[] progress = tag.getIntArray("CookingProgress");
        int[] totalTime = tag.getIntArray("CookingTotalTime");
        byte[] cookedBytes = tag.getByteArray("SlotCooked");

        for (int i = 0; i < MAX_SLOTS; i++) {
            cookingProgress[i] = i < progress.length ? progress[i] : 0;
            cookingTotalTime[i] = i < totalTime.length ? totalTime[i] : 0;
            slotCooked[i] = i < cookedBytes.length && cookedBytes[i] != 0;
        }

        normalCookingProgress = tag.getInt("NormalCookingProgress");
        normalCookingTotalTime = tag.getInt("NormalCookingTotalTime");

        // 调味料数据
        appliedSeasonings.clear();
        if (tag.contains("AppliedSeasonings", Tag.TAG_LIST)) {
            ListTag seasoningList = tag.getList("AppliedSeasonings", Tag.TAG_COMPOUND);
            for (int i = 0; i < seasoningList.size(); i++) {
                CompoundTag seasoningTag = seasoningList.getCompound(i);
                try {
                    SeasoningType type = SeasoningType.valueOf(seasoningTag.getString("Type"));
                    appliedSeasonings.add(type);
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveAdditional(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ==================== 静态Tick方法 ====================

    public static void tick(Level level, BlockPos pos, BlockState state, KaojiaBlockEntity blockEntity) {
        if (!level.isClientSide()) {
            blockEntity.serverTick();
        }
    }
}
