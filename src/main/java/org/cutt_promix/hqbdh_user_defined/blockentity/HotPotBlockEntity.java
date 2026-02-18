package org.cutt_promix.hqbdh_user_defined.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.cutt_promix.hqbdh_user_defined.block.AbstractHotPotBlock;
import org.cutt_promix.hqbdh_user_defined.item.JiaoziItem;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * 火锅方块实体 - 双栈独立动画系统
 *
 * ====== 层级与传递规则 ======
 *
 * 【SINGLE】上下方都无同类方块
 *   stack1: 动画完成 → 移到自身stack2(进度归零)
 *   stack2: 动画完成 → 移到自身stack1(进度归零)
 *
 * 【MIDDLE】上下方都有同类方块
 *   stack1: 动画完成 → 传给上方方块的stack1
 *   stack2: 动画完成 → 传给下方方块的stack2
 *
 * 【TOP】上方无同类方块,下方有同类方块
 *   stack1: 动画完成 → 移到自身stack2
 *   stack2: 动画完成 → 传给下方方块的stack2
 *
 * 【BOTTOM】上方有同类方块,下方无同类方块
 *   stack1: 动画完成 → 传给上方方块的stack1
 *   stack2: 动画完成 → 移到自身stack1
 *
 * ====== 轨迹定义(全部由渲染器根据progress计算) ======
 *
 * progress 范围: 0.0 → 1.0
 * 每个栈独立维护自己的progress
 * 到达1.0时尝试传递,失败则停在1.0等待
 */
public class HotPotBlockEntity extends BlockEntity {

    public static final TagKey<Block> HEAT_SOURCES = BlockTags.create(
            new ResourceLocation("farmersdelight", "heat_sources")
    );

    // ========== 物品栈 ==========
    private ItemStack stack1 = ItemStack.EMPTY;
    private ItemStack stack2 = ItemStack.EMPTY;

    // ========== 动画进度(0.0 ~ 1.0) ==========
    private float stack1Progress = 0f;
    private float stack2Progress = 0f;
    private float prevStack1Progress = 0f;
    private float prevStack2Progress = 0f;

    /** 每tick进度增量 - 正常速度(直线传输用) */
    public static final float ANIMATION_SPEED = 0.008f;

    /** 每tick进度增量 - 慢速(TOP/SINGLE的上升下降阶段) */
    public static final float ANIMATION_SPEED_SLOW = 0.005f;

    // ========== 层级缓存 ==========
    public enum LayerType {
        TOP,
        MIDDLE,
        BOTTOM,
        SINGLE
    }

    private LayerType cachedLayerType = LayerType.SINGLE;
    private boolean layerTypeDirty = true;

    // ========== 热源检测缓存 ==========
    private boolean hasHeatSource = false;
    private boolean heatSourceDirty = true;
    private int heatSourceCheckCooldown = 0;
    private static final int HEAT_CHECK_INTERVAL = 20;

    // ========== 烹饪系统 ==========
    private int stack1CookTime = 0;
    private int stack2CookTime = 0;
    private int stack1CookTimeTotal = 0;
    private int stack2CookTimeTotal = 0;

    /** 烹饪速度倍率 - 值越小烹饪越快(0.5 = 原时间的一半 = 两倍速) */
    private static final float COOK_SPEED_MULTIPLIER = 0.5f;

    public HotPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOT_POT.get(), pos, state);
    }

    // ================================================================
    // ==================== 物品栈访问 ================================
    // ================================================================

    public ItemStack getStack1() {
        return stack1;
    }

    public ItemStack getStack2() {
        return stack2;
    }

    public void setStack1(ItemStack stack) {
        this.stack1 = stack;
        this.stack1CookTime = 0;
        this.stack1CookTimeTotal = 0;
        if (stack.isEmpty()) {
            stack1Progress = 0f;
            prevStack1Progress = 0f;
        }
        setChanged();
        syncToClient();
    }

    public void setStack2(ItemStack stack) {
        this.stack2 = stack;
        this.stack2CookTime = 0;
        this.stack2CookTimeTotal = 0;
        if (stack.isEmpty()) {
            stack2Progress = 0f;
            prevStack2Progress = 0f;
        }
        setChanged();
        syncToClient();
    }

    /** 不触发同步的版本,用于方块转换时保留物品 */
    public void setStack1NoSync(ItemStack stack) {
        this.stack1 = stack;
    }

    public void setStack2NoSync(ItemStack stack) {
        this.stack2 = stack;
    }

    // ================================================================
    // ==================== 动画进度访问 ==============================
    // ================================================================

    public float getStack1Progress() {
        return stack1Progress;
    }

    public float getStack2Progress() {
        return stack2Progress;
    }

    public float getPrevStack1Progress() {
        return prevStack1Progress;
    }

    public float getPrevStack2Progress() {
        return prevStack2Progress;
    }

    public void setStack1ProgressDirectly(float progress) {
        this.stack1Progress = progress;
        this.prevStack1Progress = progress;
    }

    public void setStack2ProgressDirectly(float progress) {
        this.stack2Progress = progress;
        this.prevStack2Progress = progress;
    }

    /**
     * 获取stack1的平滑进度(渲染用)
     */
    public float getSmoothedStack1Progress(float partialTick) {
        return safeLerp(prevStack1Progress, stack1Progress, partialTick);
    }

    /**
     * 获取stack2的平滑进度(渲染用)
     */
    public float getSmoothedStack2Progress(float partialTick) {
        return safeLerp(prevStack2Progress, stack2Progress, partialTick);
    }

    private float safeLerp(float prev, float curr, float partialTick) {
        return prev + (curr - prev) * partialTick;
    }

    // ================================================================
    // ==================== 层级 ======================================
    // ================================================================

    public LayerType getLayerType() {
        if (layerTypeDirty && level != null) {
            LayerType oldType = cachedLayerType;
            updateLayerType(getBlockState());
            layerTypeDirty = false;
            if (oldType != cachedLayerType) {
                handleLayerTransition(oldType, cachedLayerType);
            }
        }
        return cachedLayerType;
    }

    public void markLayerTypeDirty() {
        this.layerTypeDirty = true;
        this.heatSourceDirty = true;
    }

    public boolean hasHeatSource() {
        return hasHeatSource;
    }

    public void markHeatSourceDirty() {
        this.heatSourceDirty = true;
    }

    // ================================================================
    // ==================== 主 Tick ===================================
    // ================================================================

    public void tick(Level level, BlockPos pos, BlockState state) {
        // 更新层级缓存
        if (layerTypeDirty) {
            LayerType oldType = cachedLayerType;
            updateLayerType(state);
            layerTypeDirty = false;
            if (oldType != cachedLayerType) {
                handleLayerTransition(oldType, cachedLayerType);
            }
        }

        // 热源检测
        if (heatSourceDirty || heatSourceCheckCooldown <= 0) {
            updateHeatSource(level, pos, state);
            heatSourceDirty = false;
            heatSourceCheckCooldown = HEAT_CHECK_INTERVAL;
        } else {
            heatSourceCheckCooldown--;
        }

        // 动画推进
        tickStack1Animation(level, pos);
        tickStack2Animation(level, pos);

        // 烹饪(仅服务端,仅有热源时)
        if (!level.isClientSide && hasHeatSource) {
            tickCooking(level);
        }
    }

    public void tick() {
        if (level != null) {
            tick(level, worldPosition, getBlockState());
        }
    }

    // ================================================================
    // ==================== Stack1 动画 Tick ===========================
    // ================================================================

    private void tickStack1Animation(Level level, BlockPos pos) {
        if (stack1.isEmpty()) return;

        prevStack1Progress = stack1Progress;

        if (stack1Progress < 1.0f) {
            float speed = (cachedLayerType == LayerType.TOP || cachedLayerType == LayerType.SINGLE)
                    ? ANIMATION_SPEED_SLOW : ANIMATION_SPEED;
            stack1Progress += speed;
            if (stack1Progress >= 1.0f) {
                stack1Progress = 1.0f;
                if (!level.isClientSide) {
                    tryStack1Transfer(level, pos);
                }
            }
        } else {
            if (!level.isClientSide) {
                tryStack1Transfer(level, pos);
            }
        }
    }

    // ================================================================
    // ==================== Stack2 动画 Tick ===========================
    // ================================================================

    private void tickStack2Animation(Level level, BlockPos pos) {
        if (stack2.isEmpty()) return;

        prevStack2Progress = stack2Progress;

        if (stack2Progress < 1.0f) {
            float speed = (cachedLayerType == LayerType.BOTTOM || cachedLayerType == LayerType.SINGLE)
                    ? ANIMATION_SPEED_SLOW : ANIMATION_SPEED;
            stack2Progress += speed;
            if (stack2Progress >= 1.0f) {
                stack2Progress = 1.0f;
                if (!level.isClientSide) {
                    tryStack2Transfer(level, pos);
                }
            }
        } else {
            if (!level.isClientSide) {
                tryStack2Transfer(level, pos);
            }
        }
    }

    // ================================================================
    // ==================== 传递逻辑 ==================================
    // ================================================================

    private boolean tryStack1Transfer(Level level, BlockPos pos) {
        if (stack1.isEmpty()) return false;

        switch (cachedLayerType) {
            case SINGLE -> {
                if (stack2.isEmpty()) {
                    internalMoveStack1ToStack2();
                    return true;
                }
                return false;
            }
            case MIDDLE, BOTTOM -> {
                return transferStack1Up(level, pos);
            }
            case TOP -> {
                if (stack2.isEmpty()) {
                    internalMoveStack1ToStack2();
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    private boolean tryStack2Transfer(Level level, BlockPos pos) {
        if (stack2.isEmpty()) return false;

        switch (cachedLayerType) {
            case SINGLE -> {
                if (stack1.isEmpty()) {
                    internalMoveStack2ToStack1();
                    return true;
                }
                return false;
            }
            case MIDDLE, TOP -> {
                return transferStack2Down(level, pos);
            }
            case BOTTOM -> {
                if (stack1.isEmpty()) {
                    internalMoveStack2ToStack1();
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    private void internalMoveStack1ToStack2() {
        stack2 = stack1.copy();
        stack2Progress = 0f;
        prevStack2Progress = 0f;
        stack2CookTime = stack1CookTime;
        stack2CookTimeTotal = stack1CookTimeTotal;

        stack1 = ItemStack.EMPTY;
        stack1Progress = 0f;
        prevStack1Progress = 0f;
        stack1CookTime = 0;
        stack1CookTimeTotal = 0;

        setChanged();
        syncToClient();
    }

    private void internalMoveStack2ToStack1() {
        stack1 = stack2.copy();
        stack1Progress = 0f;
        prevStack1Progress = 0f;
        stack1CookTime = stack2CookTime;
        stack1CookTimeTotal = stack2CookTimeTotal;

        stack2 = ItemStack.EMPTY;
        stack2Progress = 0f;
        prevStack2Progress = 0f;
        stack2CookTime = 0;
        stack2CookTimeTotal = 0;

        setChanged();
        syncToClient();
    }

    private boolean transferStack1Up(Level level, BlockPos pos) {
        if (stack1.isEmpty()) return false;

        BlockPos abovePos = pos.above();
        if (level.getBlockEntity(abovePos) instanceof HotPotBlockEntity aboveBE) {
            if (aboveBE.stack1.isEmpty()) {
                aboveBE.stack1 = stack1.copy();
                aboveBE.stack1Progress = 0f;
                aboveBE.prevStack1Progress = 0f;
                aboveBE.stack1CookTime = stack1CookTime;
                aboveBE.stack1CookTimeTotal = stack1CookTimeTotal;
                aboveBE.setChanged();
                aboveBE.syncToClient();

                stack1 = ItemStack.EMPTY;
                stack1Progress = 0f;
                prevStack1Progress = 0f;
                stack1CookTime = 0;
                stack1CookTimeTotal = 0;
                setChanged();
                syncToClient();
                return true;
            }
            return false;
        } else {
            Block.popResource(level, abovePos, stack1.copy());
            stack1 = ItemStack.EMPTY;
            stack1Progress = 0f;
            prevStack1Progress = 0f;
            stack1CookTime = 0;
            stack1CookTimeTotal = 0;
            setChanged();
            syncToClient();
            return true;
        }
    }

    private boolean transferStack2Down(Level level, BlockPos pos) {
        if (stack2.isEmpty()) return false;

        BlockPos belowPos = pos.below();
        if (level.getBlockEntity(belowPos) instanceof HotPotBlockEntity belowBE) {
            if (belowBE.stack2.isEmpty()) {
                belowBE.stack2 = stack2.copy();
                belowBE.stack2Progress = 0f;
                belowBE.prevStack2Progress = 0f;
                belowBE.stack2CookTime = stack2CookTime;
                belowBE.stack2CookTimeTotal = stack2CookTimeTotal;
                belowBE.setChanged();
                belowBE.syncToClient();

                stack2 = ItemStack.EMPTY;
                stack2Progress = 0f;
                prevStack2Progress = 0f;
                stack2CookTime = 0;
                stack2CookTimeTotal = 0;
                setChanged();
                syncToClient();
                return true;
            }
            return false;
        } else {
            Block.popResource(level, pos, stack2.copy());
            stack2 = ItemStack.EMPTY;
            stack2Progress = 0f;
            prevStack2Progress = 0f;
            stack2CookTime = 0;
            stack2CookTimeTotal = 0;
            setChanged();
            syncToClient();
            return true;
        }
    }

    // ================================================================
    // ==================== 烹饪系统（★ 修改：特殊处理饺子） ===========
    // ================================================================

    private void tickCooking(Level level) {
        // Stack1 烹饪
        if (!stack1.isEmpty()) {
            cookStack1(level);
        } else {
            stack1CookTime = 0;
            stack1CookTimeTotal = 0;
        }

        // Stack2 烹饪
        if (!stack2.isEmpty()) {
            cookStack2(level);
        } else {
            stack2CookTime = 0;
            stack2CookTimeTotal = 0;
        }
    }

    private void cookStack1(Level level) {
        // ★ 特殊处理：饺子物品
        if (JiaoziItem.isJiaozi(stack1) && !JiaoziItem.isCooked(stack1)) {
            if (stack1CookTimeTotal == 0) {
                // 获取饺子专属烹饪时间
                int rawTime = JiaoziItem.getCookTime(stack1, level);
                stack1CookTimeTotal = Math.max(1, (int) (rawTime * COOK_SPEED_MULTIPLIER));
                stack1CookTime = 0;
            }
            if (stack1CookTimeTotal > 0) {
                stack1CookTime++;
                if (stack1CookTime >= stack1CookTimeTotal) {
                    // 烹饪完成：将生饺子变为熟饺子
                    stack1 = JiaoziItem.cookJiaozi(stack1, level);
                    stack1CookTime = 0;
                    stack1CookTimeTotal = -1; // 标记已完成，不再烹饪
                    setChanged();
                    syncToClient();
                }
            }
            return;
        }

        // 普通物品的营火配方烹饪
        if (stack1CookTimeTotal == 0) {
            Optional<CampfireCookingRecipe> recipe = findCampfireRecipe(level, stack1);
            if (recipe.isPresent()) {
                stack1CookTimeTotal = Math.max(1, (int) (recipe.get().getCookingTime() * COOK_SPEED_MULTIPLIER));
                stack1CookTime = 0;
            } else {
                stack1CookTimeTotal = -1;
            }
        }
        if (stack1CookTimeTotal > 0) {
            stack1CookTime++;
            if (stack1CookTime >= stack1CookTimeTotal) {
                Optional<CampfireCookingRecipe> recipe = findCampfireRecipe(level, stack1);
                if (recipe.isPresent()) {
                    ItemStack result = recipe.get().getResultItem(level.registryAccess()).copy();
                    result.setCount(stack1.getCount());
                    stack1 = result;
                    stack1CookTime = 0;
                    stack1CookTimeTotal = 0;
                    setChanged();
                    syncToClient();
                } else {
                    stack1CookTimeTotal = -1;
                }
            }
        }
    }

    private void cookStack2(Level level) {
        // ★ 特殊处理：饺子物品
        if (JiaoziItem.isJiaozi(stack2) && !JiaoziItem.isCooked(stack2)) {
            if (stack2CookTimeTotal == 0) {
                int rawTime = JiaoziItem.getCookTime(stack2, level);
                stack2CookTimeTotal = Math.max(1, (int) (rawTime * COOK_SPEED_MULTIPLIER));
                stack2CookTime = 0;
            }
            if (stack2CookTimeTotal > 0) {
                stack2CookTime++;
                if (stack2CookTime >= stack2CookTimeTotal) {
                    stack2 = JiaoziItem.cookJiaozi(stack2, level);
                    stack2CookTime = 0;
                    stack2CookTimeTotal = -1;
                    setChanged();
                    syncToClient();
                }
            }
            return;
        }

        // 普通物品的营火配方烹饪
        if (stack2CookTimeTotal == 0) {
            Optional<CampfireCookingRecipe> recipe = findCampfireRecipe(level, stack2);
            if (recipe.isPresent()) {
                stack2CookTimeTotal = Math.max(1, (int) (recipe.get().getCookingTime() * COOK_SPEED_MULTIPLIER));
                stack2CookTime = 0;
            } else {
                stack2CookTimeTotal = -1;
            }
        }
        if (stack2CookTimeTotal > 0) {
            stack2CookTime++;
            if (stack2CookTime >= stack2CookTimeTotal) {
                Optional<CampfireCookingRecipe> recipe = findCampfireRecipe(level, stack2);
                if (recipe.isPresent()) {
                    ItemStack result = recipe.get().getResultItem(level.registryAccess()).copy();
                    result.setCount(stack2.getCount());
                    stack2 = result;
                    stack2CookTime = 0;
                    stack2CookTimeTotal = 0;
                    setChanged();
                    syncToClient();
                } else {
                    stack2CookTimeTotal = -1;
                }
            }
        }
    }

    private Optional<CampfireCookingRecipe> findCampfireRecipe(Level level, ItemStack input) {
        if (input.isEmpty()) return Optional.empty();
        ItemStack testStack = input.copy();
        testStack.setCount(1);
        SimpleContainer container = new SimpleContainer(testStack);
        return level.getRecipeManager().getRecipeFor(RecipeType.CAMPFIRE_COOKING, container, level);
    }

    // ================================================================
    // ==================== 热源检测 ==================================
    // ================================================================

    private void updateHeatSource(Level level, BlockPos pos, BlockState state) {
        BlockPos bottomPos = pos;
        while (true) {
            BlockPos belowPos = bottomPos.below();
            BlockState belowState = level.getBlockState(belowPos);
            if (belowState.is(AbstractHotPotBlock.HOT_POT_BLOCKS)) {
                bottomPos = belowPos;
            } else {
                break;
            }
        }

        BlockPos heatCheckPos = bottomPos.below();
        BlockState heatCheckState = level.getBlockState(heatCheckPos);
        this.hasHeatSource = heatCheckState.is(HEAT_SOURCES);
    }

    // ================================================================
    // ==================== 层级计算 ==================================
    // ================================================================

    private void updateLayerType(BlockState state) {
        if (!(state.getBlock() instanceof AbstractHotPotBlock)) {
            cachedLayerType = LayerType.SINGLE;
            return;
        }

        boolean exposedAbove = state.getValue(AbstractHotPotBlock.UP);
        boolean exposedBelow = state.getValue(AbstractHotPotBlock.DOWN);

        boolean hasAbove = !exposedAbove;
        boolean hasBelow = !exposedBelow;

        if (!hasAbove && !hasBelow) {
            cachedLayerType = LayerType.SINGLE;
        } else if (!hasAbove && hasBelow) {
            cachedLayerType = LayerType.TOP;
        } else if (hasAbove && !hasBelow) {
            cachedLayerType = LayerType.BOTTOM;
        } else {
            cachedLayerType = LayerType.MIDDLE;
        }
    }

    private void handleLayerTransition(LayerType oldType, LayerType newType) {
        if (!stack1.isEmpty()) {
            float[] oldPos = TrajectoryHelper.getStack1Position(oldType, stack1Progress);
            float newProg = TrajectoryHelper.reverseStack1Progress(newType, oldPos);
            stack1Progress = clamp01(newProg);
            prevStack1Progress = stack1Progress;
        }

        if (!stack2.isEmpty()) {
            float[] oldPos = TrajectoryHelper.getStack2Position(oldType, stack2Progress);
            float newProg = TrajectoryHelper.reverseStack2Progress(newType, oldPos);
            stack2Progress = clamp01(newProg);
            prevStack2Progress = stack2Progress;
        }
    }

    private float clamp01(float v) {
        return Math.max(0f, Math.min(1.0f, v));
    }

    // ================================================================
    // ==================== NBT =======================================
    // ================================================================

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Stack1", stack1.save(new CompoundTag()));
        tag.put("Stack2", stack2.save(new CompoundTag()));
        tag.putFloat("Stack1Progress", stack1Progress);
        tag.putFloat("Stack2Progress", stack2Progress);
        tag.putBoolean("HasHeatSource", hasHeatSource);
        tag.putInt("Stack1CookTime", stack1CookTime);
        tag.putInt("Stack2CookTime", stack2CookTime);
        tag.putInt("Stack1CookTimeTotal", stack1CookTimeTotal);
        tag.putInt("Stack2CookTimeTotal", stack2CookTimeTotal);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stack1 = ItemStack.of(tag.getCompound("Stack1"));
        stack2 = ItemStack.of(tag.getCompound("Stack2"));
        stack1Progress = tag.getFloat("Stack1Progress");
        stack2Progress = tag.getFloat("Stack2Progress");
        prevStack1Progress = stack1Progress;
        prevStack2Progress = stack2Progress;
        hasHeatSource = tag.getBoolean("HasHeatSource");
        stack1CookTime = tag.getInt("Stack1CookTime");
        stack2CookTime = tag.getInt("Stack2CookTime");
        stack1CookTimeTotal = tag.getInt("Stack1CookTimeTotal");
        stack2CookTimeTotal = tag.getInt("Stack2CookTimeTotal");
        layerTypeDirty = true;
        heatSourceDirty = true;
    }

    // ================================================================
    // ==================== 同步 ======================================
    // ================================================================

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

    private void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void onBlockStateChange(BlockState newState) {
        layerTypeDirty = true;
        heatSourceDirty = true;
    }
}
