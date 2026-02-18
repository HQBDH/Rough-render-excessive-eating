package org.cutt_promix.hqbdh_user_defined.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BbqStickBlockEntity extends BlockEntity {

    public static final String SLOT_ITEMS_KEY = "BbqSlotItems";
    public static final int MAX_SLOTS = 5;

    // ==================== 调味料 NBT 键 ====================
    public static final String TAG_HAS_OIL = "HasOil";
    public static final String TAG_HAS_RED_OIL = "HasRedOil";
    public static final String TAG_HAS_CUMIN = "HasCumin";
    public static final String TAG_HAS_SOY_SAUCE = "HasSoySauce";
    public static final String TAG_HAS_CHILI_POWDER = "HasChiliPowder";
    // ★★★ 新增：铀调味料 NBT 键 ★★★
    public static final String TAG_HAS_URANIUM = "HasUranium";
    public static final String TAG_HAS_URANIUM_SHARD = "HasUraniumShard";

    // 兼容旧版 NBT 键
    public static final String TAG_OIL_SOAKED = "OilSoaked";
    public static final String TAG_RED_OIL_SOAKED = "RedOilSoaked";
    public static final String TAG_CUMIN_SOAKED = "CuminSoaked";
    public static final String TAG_SOY_SAUCE_SOAKED = "SoySauceSoaked";
    public static final String TAG_CHILI_POWDER_SOAKED = "ChiliPowderSoaked";

    private List<ItemStack> slotItems = new ArrayList<>();

    // 调味料状态字段
    private boolean hasOil = false;
    private boolean hasRedOil = false;
    private boolean hasCumin = false;
    private boolean hasSoySauce = false;
    private boolean hasChiliPowder = false;
    // ★★★ 新增：铀调味料状态字段 ★★★
    private boolean hasUranium = false;
    private boolean hasUraniumShard = false;

    private ItemStack cachedItemStack = null;
    private boolean itemStackDirty = true;

    public BbqStickBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BBQ_STICK_BLOCK.get(), pos, state);
        for (int i = 0; i < MAX_SLOTS; i++) {
            slotItems.add(ItemStack.EMPTY);
        }
    }

    public ItemStack getCachedItemStack() {
        if (itemStackDirty || cachedItemStack == null) {
            cachedItemStack = createItemStack();
            itemStackDirty = false;
        }
        return cachedItemStack;
    }

    private void markItemStackDirty() {
        this.itemStackDirty = true;
    }

    // ==================== 物品操作 ====================

    public List<ItemStack> getSlotItems() {
        return new ArrayList<>(slotItems);
    }

    public void setSlotItems(List<ItemStack> items) {
        this.slotItems.clear();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (i < items.size()) {
                this.slotItems.add(items.get(i).copy());
            } else {
                this.slotItems.add(ItemStack.EMPTY);
            }
        }
        markItemStackDirty();
        setChanged();
        syncToClient();
    }

    public ItemStack getSlotItem(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return ItemStack.EMPTY;
        return slotItems.get(slot);
    }

    public void setSlotItem(int slot, ItemStack item) {
        if (slot < 0 || slot >= MAX_SLOTS) return;
        slotItems.set(slot, item.copy());
        markItemStackDirty();
        setChanged();
        syncToClient();
    }

    public boolean hasAnyItem() {
        for (ItemStack item : slotItems) {
            if (!item.isEmpty()) return true;
        }
        return false;
    }

    public int getItemCount() {
        int count = 0;
        for (ItemStack item : slotItems) {
            if (!item.isEmpty()) count++;
        }
        return count;
    }

    // ==================== 数据传递 ====================

    public void loadFromItemStack(ItemStack stack) {
        if (stack.getItem() instanceof BbqStickItem) {
            List<ItemStack> items = BbqStickItem.getSlotItems(stack);
            this.slotItems.clear();
            for (int i = 0; i < MAX_SLOTS; i++) {
                if (i < items.size()) {
                    this.slotItems.add(items.get(i).copy());
                } else {
                    this.slotItems.add(ItemStack.EMPTY);
                }
            }

            // 加载调味料数据
            if (stack.hasTag()) {
                CompoundTag tag = stack.getTag();
                this.hasOil = tag.getBoolean(TAG_HAS_OIL) || tag.getBoolean(TAG_OIL_SOAKED);
                this.hasRedOil = tag.getBoolean(TAG_HAS_RED_OIL) || tag.getBoolean(TAG_RED_OIL_SOAKED);
                this.hasCumin = tag.getBoolean(TAG_HAS_CUMIN) || tag.getBoolean(TAG_CUMIN_SOAKED);
                this.hasSoySauce = tag.getBoolean(TAG_HAS_SOY_SAUCE) || tag.getBoolean(TAG_SOY_SAUCE_SOAKED);
                this.hasChiliPowder = tag.getBoolean(TAG_HAS_CHILI_POWDER) || tag.getBoolean(TAG_CHILI_POWDER_SOAKED);
                // ★★★ 新增：加载铀调味料 ★★★
                this.hasUranium = tag.getBoolean(TAG_HAS_URANIUM);
                this.hasUraniumShard = tag.getBoolean(TAG_HAS_URANIUM_SHARD);
            } else {
                this.hasOil = false;
                this.hasRedOil = false;
                this.hasCumin = false;
                this.hasSoySauce = false;
                this.hasChiliPowder = false;
                this.hasUranium = false;
                this.hasUraniumShard = false;
            }

            markItemStackDirty();
            setChanged();
            syncToClient();
        }
    }

    public ItemStack createItemStack() {
        ItemStack stack = new ItemStack(ModItems.BBQ_STICK.get());

        // 写入食材
        BbqStickItem.setSlotItems(stack, slotItems);

        // 写入调味料数据
        CompoundTag tag = stack.getOrCreateTag();
        if (hasOil) tag.putBoolean(TAG_HAS_OIL, true);
        if (hasRedOil) tag.putBoolean(TAG_HAS_RED_OIL, true);
        if (hasCumin) tag.putBoolean(TAG_HAS_CUMIN, true);
        if (hasSoySauce) tag.putBoolean(TAG_HAS_SOY_SAUCE, true);
        if (hasChiliPowder) tag.putBoolean(TAG_HAS_CHILI_POWDER, true);
        // ★★★ 新增：写入铀调味料 ★★★
        if (hasUranium) tag.putBoolean(TAG_HAS_URANIUM, true);
        if (hasUraniumShard) tag.putBoolean(TAG_HAS_URANIUM_SHARD, true);

        return stack;
    }

    // ==================== NBT 序列化 ====================

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveSlotItems(tag);
        saveSeasonings(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        loadSlotItems(tag);
        loadSeasonings(tag);
        markItemStackDirty();
    }

    private void saveSlotItems(CompoundTag tag) {
        ListTag listTag = new ListTag();
        for (int i = 0; i < MAX_SLOTS; i++) {
            CompoundTag itemTag = new CompoundTag();
            if (i < slotItems.size() && !slotItems.get(i).isEmpty()) {
                slotItems.get(i).save(itemTag);
            }
            listTag.add(itemTag);
        }
        tag.put(SLOT_ITEMS_KEY, listTag);
    }

    private void loadSlotItems(CompoundTag tag) {
        slotItems.clear();
        if (tag.contains(SLOT_ITEMS_KEY, Tag.TAG_LIST)) {
            ListTag listTag = tag.getList(SLOT_ITEMS_KEY, Tag.TAG_COMPOUND);
            for (int i = 0; i < MAX_SLOTS; i++) {
                if (i < listTag.size()) {
                    CompoundTag itemTag = listTag.getCompound(i);
                    if (!itemTag.isEmpty()) {
                        slotItems.add(ItemStack.of(itemTag));
                    } else {
                        slotItems.add(ItemStack.EMPTY);
                    }
                } else {
                    slotItems.add(ItemStack.EMPTY);
                }
            }
        } else {
            for (int i = 0; i < MAX_SLOTS; i++) {
                slotItems.add(ItemStack.EMPTY);
            }
        }
    }

    private void saveSeasonings(CompoundTag tag) {
        if (hasOil) tag.putBoolean(TAG_HAS_OIL, true);
        if (hasRedOil) tag.putBoolean(TAG_HAS_RED_OIL, true);
        if (hasCumin) tag.putBoolean(TAG_HAS_CUMIN, true);
        if (hasSoySauce) tag.putBoolean(TAG_HAS_SOY_SAUCE, true);
        if (hasChiliPowder) tag.putBoolean(TAG_HAS_CHILI_POWDER, true);
        // ★★★ 新增 ★★★
        if (hasUranium) tag.putBoolean(TAG_HAS_URANIUM, true);
        if (hasUraniumShard) tag.putBoolean(TAG_HAS_URANIUM_SHARD, true);
    }

    private void loadSeasonings(CompoundTag tag) {
        this.hasOil = tag.getBoolean(TAG_HAS_OIL) || tag.getBoolean(TAG_OIL_SOAKED);
        this.hasRedOil = tag.getBoolean(TAG_HAS_RED_OIL) || tag.getBoolean(TAG_RED_OIL_SOAKED);
        this.hasCumin = tag.getBoolean(TAG_HAS_CUMIN) || tag.getBoolean(TAG_CUMIN_SOAKED);
        this.hasSoySauce = tag.getBoolean(TAG_HAS_SOY_SAUCE) || tag.getBoolean(TAG_SOY_SAUCE_SOAKED);
        this.hasChiliPowder = tag.getBoolean(TAG_HAS_CHILI_POWDER) || tag.getBoolean(TAG_CHILI_POWDER_SOAKED);
        // ★★★ 新增 ★★★
        this.hasUranium = tag.getBoolean(TAG_HAS_URANIUM);
        this.hasUraniumShard = tag.getBoolean(TAG_HAS_URANIUM_SHARD);
    }

    // ==================== 网络同步 ====================

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        saveSlotItems(tag);
        saveSeasonings(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }
}