package org.cutt_promix.hqbdh_user_defined.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * HotPotTrue方块实体 - 锅底配方检测与方块切换
 *
 * 双栈系统：stack1和stack2各存放一个物品
 * 物品渲染在底部0.2f高度，两个物品间隔排列
 *
 * 配方检测规则（栈中两物品组合，无序）：
 * 1. water_bucket + salt → plain_hot_pot
 * 2. milk + salt → milk_hot_pot
 * 3. water_bucket + tomato → tomato_hot_pot
 * 4. spicy + water_bucket → spicy_hot_pot
 * 5. strawberries + milk → strawberry_marshmallow_pot
 */
public class HotPotTrueBlockEntity extends BlockEntity {

    // ========== 物品标签 ==========
    public static final TagKey<Item> TAG_SALT = TagKey.create(Registries.ITEM,
            new ResourceLocation(Hqbdh_user_defined.MODID, "salt"));
    public static final TagKey<Item> TAG_TOMATO = TagKey.create(Registries.ITEM,
            new ResourceLocation(Hqbdh_user_defined.MODID, "tomato"));
    public static final TagKey<Item> TAG_SPICY = TagKey.create(Registries.ITEM,
            new ResourceLocation(Hqbdh_user_defined.MODID, "spicy"));
    public static final TagKey<Item> TAG_STRAWBERRIES = TagKey.create(Registries.ITEM,
            new ResourceLocation(Hqbdh_user_defined.MODID, "strawberries"));
    public static final TagKey<Item> TAG_MILK = TagKey.create(Registries.ITEM,
            new ResourceLocation(Hqbdh_user_defined.MODID, "milk"));

    // ========== 物品栈 ==========
    private ItemStack stack1 = ItemStack.EMPTY;
    private ItemStack stack2 = ItemStack.EMPTY;

    /** 配方检测冷却，避免每tick都检测 */
    private int recipeCheckCooldown = 0;
    private static final int RECIPE_CHECK_INTERVAL = 10;

    public HotPotTrueBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOT_POT_TRUE.get(), pos, state);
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
        recipeCheckCooldown = 0; // 立即检测配方
        setChanged();
        syncToClient();
    }

    public void setStack2(ItemStack stack) {
        this.stack2 = stack;
        recipeCheckCooldown = 0; // 立即检测配方
        setChanged();
        syncToClient();
    }

    // ================================================================
    // ==================== Tick ======================================
    // ================================================================

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;

        // 配方检测
        if (recipeCheckCooldown <= 0) {
            checkRecipeAndConvert(level, pos);
            recipeCheckCooldown = RECIPE_CHECK_INTERVAL;
        } else {
            recipeCheckCooldown--;
        }
    }

    // ================================================================
    // ==================== 配方检测与方块切换 ==========================
    // ================================================================

    private void checkRecipeAndConvert(Level level, BlockPos pos) {
        // 需要两个栈都不为空才检测
        if (stack1.isEmpty() || stack2.isEmpty()) return;

        Block targetBlock = findMatchingRecipe(stack1, stack2);
        if (targetBlock == null) return;

        // 消耗物品并切换方块
        convertToHotPot(level, pos, targetBlock);
    }

    /**
     * 无序匹配两个物品的组合配方
     * @return 匹配的目标方块，null表示无匹配
     */
    @Nullable
    private Block findMatchingRecipe(ItemStack a, ItemStack b) {
        // 配方1: water_bucket + salt → plain_hot_pot
        if (matchPair(a, b, this::isWaterBucket, this::isSalt)) {
            return ModBlocks.PLAIN_HOT_POT.get();
        }

        // 配方2: milk + salt → milk_hot_pot
        if (matchPair(a, b, this::isMilk, this::isSalt)) {
            return ModBlocks.MILK_HOT_POT.get();
        }

        // 配方3: water_bucket + tomato → tomato_hot_pot
        if (matchPair(a, b, this::isWaterBucket, this::isTomato)) {
            return ModBlocks.TOMATO_HOT_POT.get();
        }

        // 配方4: spicy + water_bucket → spicy_hot_pot
        if (matchPair(a, b, this::isSpicy, this::isWaterBucket)) {
            return ModBlocks.SPICY_HOT_POT.get();
        }

        // 配方5: strawberries + milk → strawberry_marshmallow_pot
        if (matchPair(a, b, this::isStrawberries, this::isMilk)) {
            return ModBlocks.STRAWBERRY_MARSHMALLOW_POT.get();
        }

        return null;
    }

    /**
     * 无序匹配：(a匹配条件1 && b匹配条件2) || (a匹配条件2 && b匹配条件1)
     */
    private boolean matchPair(ItemStack a, ItemStack b,
                              java.util.function.Predicate<ItemStack> cond1,
                              java.util.function.Predicate<ItemStack> cond2) {
        return (cond1.test(a) && cond2.test(b)) || (cond1.test(b) && cond2.test(a));
    }

    // ========== 物品匹配谓词 ==========

    private boolean isWaterBucket(ItemStack stack) {
        return stack.is(Items.WATER_BUCKET);
    }

    private boolean isSalt(ItemStack stack) {
        return stack.is(TAG_SALT);
    }

    private boolean isTomato(ItemStack stack) {
        return stack.is(TAG_TOMATO);
    }

    private boolean isSpicy(ItemStack stack) {
        return stack.is(TAG_SPICY);
    }

    private boolean isStrawberries(ItemStack stack) {
        return stack.is(TAG_STRAWBERRIES);
    }

    private boolean isMilk(ItemStack stack) {
        return stack.is(TAG_MILK);
    }

    // ========== 方块切换 ==========

    private void convertToHotPot(Level level, BlockPos pos, Block targetBlock) {
        // 清空物品（已被消耗为锅底）
        stack1 = ItemStack.EMPTY;
        stack2 = ItemStack.EMPTY;

        // 替换方块
        BlockState newState = targetBlock.defaultBlockState();
        level.setBlock(pos, newState, 3);

        // 新方块的实体不需要继承物品（物品已消耗变成锅底了）
    }

    // ================================================================
    // ==================== NBT =======================================
    // ================================================================

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Stack1", stack1.save(new CompoundTag()));
        tag.put("Stack2", stack2.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stack1 = ItemStack.of(tag.getCompound("Stack1"));
        stack2 = ItemStack.of(tag.getCompound("Stack2"));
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
}