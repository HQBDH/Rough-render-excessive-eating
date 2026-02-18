package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.cutt_promix.hqbdh_user_defined.blockentity.HotPotTrueBlockEntity;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.jetbrains.annotations.Nullable;

public class HotPotTrueBlock extends Block implements EntityBlock {

    // 定义凹槽碰撞箱的各个组成部分
    private static final VoxelShape SHAPE_BOTTOM = Block.box(0, 0, 0, 16, 0.1, 16);
    private static final VoxelShape SHAPE_NORTH = Block.box(0, 0, 0, 16, 15.9, 1);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0, 0, 15, 16, 15.9, 16);
    private static final VoxelShape SHAPE_EAST = Block.box(15, 0, 0, 16, 15.9, 16);
    private static final VoxelShape SHAPE_WEST = Block.box(0, 0, 0, 1, 15.9, 16);

    private static final VoxelShape COLLISION_SHAPE = Shapes.or(
            SHAPE_BOTTOM,
            SHAPE_NORTH,
            SHAPE_SOUTH,
            SHAPE_EAST,
            SHAPE_WEST
    );

    public HotPotTrueBlock(Properties properties) {
        super(properties.noOcclusion());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    // ========== 右键交互：双栈放入/取出 ==========
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HotPotTrueBlockEntity hotPot) {
            ItemStack heldItem = player.getItemInHand(hand);

            if (!heldItem.isEmpty()) {
                // 放入物品：优先stack1，满了放stack2
                if (hotPot.getStack1().isEmpty()) {
                    ItemStack toStore = heldItem.copy();
                    toStore.setCount(1);
                    hotPot.setStack1(toStore);
                    if (!player.isCreative()) {
                        heldItem.shrink(1);
                    }
                    return InteractionResult.SUCCESS;
                } else if (hotPot.getStack2().isEmpty()) {
                    ItemStack toStore = heldItem.copy();
                    toStore.setCount(1);
                    hotPot.setStack2(toStore);
                    if (!player.isCreative()) {
                        heldItem.shrink(1);
                    }
                    return InteractionResult.SUCCESS;
                }
            } else {
                // 空手取出：优先stack2（后进先出），再取stack1
                if (!hotPot.getStack2().isEmpty()) {
                    player.setItemInHand(hand, hotPot.getStack2().copy());
                    hotPot.setStack2(ItemStack.EMPTY);
                    return InteractionResult.SUCCESS;
                } else if (!hotPot.getStack1().isEmpty()) {
                    player.setItemInHand(hand, hotPot.getStack1().copy());
                    hotPot.setStack1(ItemStack.EMPTY);
                    return InteractionResult.SUCCESS;
                }
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HotPotTrueBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.HOT_POT_TRUE.get()) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof HotPotTrueBlockEntity hotPot) {
                hotPot.tick(lvl, pos, st);
            }
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof HotPotTrueBlockEntity hotPot) {
                if (!hotPot.getStack1().isEmpty()) {
                    Block.popResource(level, pos, hotPot.getStack1());
                }
                if (!hotPot.getStack2().isEmpty()) {
                    Block.popResource(level, pos, hotPot.getStack2());
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }
}