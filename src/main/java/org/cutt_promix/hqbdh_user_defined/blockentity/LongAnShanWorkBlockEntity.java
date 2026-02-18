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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 带烧烤签的案山工作台方块实体
 * 存储5个物品槽位
 */
public class LongAnShanWorkBlockEntity extends BlockEntity {

    private static final String SLOT_ITEMS_KEY = "SlotItems";
    private final ItemStack[] slotItems = new ItemStack[BbqStickItem.MAX_SLOTS];

    public LongAnShanWorkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LONG_AN_SHAN_WORK.get(), pos, state);
        // 初始化所有槽位为空
        for (int i = 0; i < slotItems.length; i++) {
            slotItems[i] = ItemStack.EMPTY;
        }
    }

    // ==================== 槽位操作 ====================

    public ItemStack getSlotItem(int slot) {
        if (slot < 0 || slot >= slotItems.length) return ItemStack.EMPTY;
        return slotItems[slot];
    }

    public void setSlotItem(int slot, ItemStack item) {
        if (slot < 0 || slot >= slotItems.length) return;
        slotItems[slot] = item.copy();
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * 设置槽位物品但不触发更新（用于清空时避免重复通知）
     */
    public void setSlotItemWithoutUpdate(int slot, ItemStack item) {
        if (slot < 0 || slot >= slotItems.length) return;
        slotItems[slot] = item.copy();
    }

    public List<ItemStack> getAllItems() {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack item : slotItems) {
            items.add(item.copy());
        }
        return items;
    }

    public int getFirstEmptySlot() {
        for (int i = 0; i < slotItems.length; i++) {
            if (slotItems[i].isEmpty()) return i;
        }
        return -1;
    }

    public int getLastFilledSlot() {
        for (int i = slotItems.length - 1; i >= 0; i--) {
            if (!slotItems[i].isEmpty()) return i;
        }
        return -1;
    }

    public int getItemCount() {
        int count = 0;
        for (ItemStack item : slotItems) {
            if (!item.isEmpty()) count++;
        }
        return count;
    }

    // ==================== NBT 保存/加载 ====================

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag listTag = new ListTag();
        for (ItemStack item : slotItems) {
            CompoundTag itemTag = new CompoundTag();
            if (!item.isEmpty()) {
                item.save(itemTag);
            }
            listTag.add(itemTag);
        }
        tag.put(SLOT_ITEMS_KEY, listTag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains(SLOT_ITEMS_KEY, Tag.TAG_LIST)) {
            ListTag listTag = tag.getList(SLOT_ITEMS_KEY, Tag.TAG_COMPOUND);
            for (int i = 0; i < slotItems.length && i < listTag.size(); i++) {
                CompoundTag itemTag = listTag.getCompound(i);
                slotItems[i] = itemTag.isEmpty() ? ItemStack.EMPTY : ItemStack.of(itemTag);
            }
        }
    }

    // ==================== 客户端同步 ====================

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
}
