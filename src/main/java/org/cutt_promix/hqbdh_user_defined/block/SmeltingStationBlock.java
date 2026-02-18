package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.cutt_promix.hqbdh_user_defined.blockentity.SmeltingStationBlockEntity;
import org.jetbrains.annotations.Nullable;

public class SmeltingStationBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    // 碰撞箱为完整方块 16x16x16
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public SmeltingStationBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 方块北面朝向玩家（玩家面对的方向的反方向）
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // 光照等级15（最大亮度）
    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return 15;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmeltingStationBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return type == ModBlockEntities.SMELTING_STATION.get()
                ? (lvl, pos, st, be) -> ((SmeltingStationBlockEntity) be).serverTick()
                : null;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof SmeltingStationBlockEntity station)) {
            return InteractionResult.PASS;
        }

        ItemStack heldItem = player.getItemInHand(hand);
        Direction hitFace = hit.getDirection();
        Direction facing = state.getValue(FACING);

        // 检查是否点击正面（方块的北面朝向）
        if (hitFace == facing) {
            // 正面交互：检查是否持有>=3个铁锭
            if (heldItem.is(Items.IRON_INGOT) && heldItem.getCount() >= 3) {
                // 消耗3个铁锭
                if (!player.isCreative()) {
                    heldItem.shrink(3);
                }
                // 弹出一个铁桶
                ItemStack bucket = new ItemStack(Items.BUCKET);
                if (!player.addItem(bucket)) {
                    ItemEntity itemEntity = new ItemEntity(level,
                            pos.getX() + 0.5 + facing.getStepX() * 0.7,
                            pos.getY() + 0.5,
                            pos.getZ() + 0.5 + facing.getStepZ() * 0.7,
                            bucket);
                    level.addFreshEntity(itemEntity);
                }
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }

        // 检查是否点击顶部
        if (hitFace == Direction.UP) {
            // 如果手持非方块物品且方块实体没有物品
            if (!heldItem.isEmpty() && !(heldItem.getItem() instanceof BlockItem)) {
                if (station.getInputItem().isEmpty()) {
                    // 放置物品
                    ItemStack toPlace = heldItem.copy();
                    toPlace.setCount(1);
                    station.setInputItem(toPlace);

                    if (!player.isCreative()) {
                        heldItem.shrink(1);
                    }
                    return InteractionResult.CONSUME;
                }
            } else if (heldItem.isEmpty()) {
                // 空手：取出产物或输入物品
                ItemStack output = station.getOutputItem();
                if (!output.isEmpty()) {
                    player.addItem(output.copy());
                    station.setOutputItem(ItemStack.EMPTY);
                    return InteractionResult.CONSUME;
                }

                ItemStack input = station.getInputItem();
                if (!input.isEmpty()) {
                    player.addItem(input.copy());
                    station.setInputItem(ItemStack.EMPTY);
                    return InteractionResult.CONSUME;
                }
            }
        }

        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof SmeltingStationBlockEntity station) {
                ItemStack input = station.getInputItem();
                if (!input.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, input));
                }
                ItemStack output = station.getOutputItem();
                if (!output.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, output));
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
