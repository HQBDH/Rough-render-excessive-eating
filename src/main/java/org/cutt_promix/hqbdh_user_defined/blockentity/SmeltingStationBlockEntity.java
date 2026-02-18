package org.cutt_promix.hqbdh_user_defined.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class SmeltingStationBlockEntity extends BlockEntity {
    private ItemStack inputItem = ItemStack.EMPTY;
    private ItemStack outputItem = ItemStack.EMPTY;
    private int smeltingProgress = 0;
    private int smeltingTotalTime = 0;
    private boolean isSmelting = false;

    public SmeltingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTING_STATION.get(), pos, state);
    }

    // ========== 物品操作 ==========

    public ItemStack getInputItem() {
        return inputItem;
    }

    public void setInputItem(ItemStack stack) {
        this.inputItem = stack;
        this.smeltingProgress = 0;
        this.isSmelting = false;

        // 检查是否有熔炉配方
        if (!stack.isEmpty() && level != null) {
            Optional<SmeltingRecipe> recipe = getRecipe(stack);
            if (recipe.isPresent()) {
                this.smeltingTotalTime = recipe.get().getCookingTime();
                this.isSmelting = true;
            }
        }

        setChanged();
        syncToClient();
    }

    public ItemStack getOutputItem() {
        return outputItem;
    }

    public void setOutputItem(ItemStack stack) {
        this.outputItem = stack;
        setChanged();
        syncToClient();
    }

    public int getSmeltingProgress() {
        return smeltingProgress;
    }

    public int getSmeltingTotalTime() {
        return smeltingTotalTime;
    }

    public boolean isSmelting() {
        return isSmelting;
    }

    // ========== 熔炼逻辑 ==========

    public void serverTick() {
        if (level == null || level.isClientSide()) return;

        if (isSmelting && !inputItem.isEmpty() && outputItem.isEmpty()) {
            smeltingProgress++;

            if (smeltingProgress >= smeltingTotalTime) {
                // 熔炼完成
                Optional<SmeltingRecipe> recipe = getRecipe(inputItem);
                if (recipe.isPresent()) {
                    ItemStack result = recipe.get().getResultItem(level.registryAccess()).copy();
                    setOutputItem(result);
                    setInputItem(ItemStack.EMPTY);
                }
                smeltingProgress = 0;
                isSmelting = false;
            }

            setChanged();
            syncToClient();
        }
    }

    private Optional<SmeltingRecipe> getRecipe(ItemStack input) {
        if (level == null) return Optional.empty();
        Container container = new SimpleContainer(input);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, container, level);
    }

    // ========== 数据同步 ==========

    private void syncToClient() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        CompoundTag inputTag = new CompoundTag();
        inputItem.save(inputTag);
        tag.put("InputItem", inputTag);

        CompoundTag outputTag = new CompoundTag();
        outputItem.save(outputTag);
        tag.put("OutputItem", outputTag);

        tag.putInt("SmeltingProgress", smeltingProgress);
        tag.putInt("SmeltingTotalTime", smeltingTotalTime);
        tag.putBoolean("IsSmelting", isSmelting);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        inputItem = ItemStack.of(tag.getCompound("InputItem"));
        outputItem = ItemStack.of(tag.getCompound("OutputItem"));
        smeltingProgress = tag.getInt("SmeltingProgress");
        smeltingTotalTime = tag.getInt("SmeltingTotalTime");
        isSmelting = tag.getBoolean("IsSmelting");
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
}
