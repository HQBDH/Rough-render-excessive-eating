package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.cutt_promix.hqbdh_user_defined.blockentity.BbqStickBlockEntity;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * BBQ签子方块
 * 支持竖直放置（地面）和倾斜放置（墙面）
 */
public class BbqStickBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {

    // 方块状态属性
    public static final EnumProperty<BbqPose> POSE = EnumProperty.create("pose", BbqPose.class);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    // ★ 空碰撞箱（玩家可以穿过）
    private static final VoxelShape SHAPE_EMPTY = Shapes.empty();

    // 选择框 - 竖直姿态（鼠标指向时显示的轮廓）
    private static final VoxelShape SHAPE_VERTICAL = Block.box(6, 0, 6, 10, 16, 10);

    // 选择框 - 倾斜姿态（根据朝向不同）
    private static final VoxelShape SHAPE_TILTED_NORTH = Block.box(6, 0, 0, 10, 14, 16);
    private static final VoxelShape SHAPE_TILTED_SOUTH = Block.box(6, 0, 0, 10, 14, 16);
    private static final VoxelShape SHAPE_TILTED_WEST = Block.box(0, 0, 6, 16, 14, 10);
    private static final VoxelShape SHAPE_TILTED_EAST = Block.box(0, 0, 6, 16, 14, 10);

    public BbqStickBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, false)
                .setValue(FACING, Direction.NORTH)
                .setValue(POSE, BbqPose.VERTICAL)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.WATERLOGGED, FACING, POSE);
    }

    @Override
    @SuppressWarnings("deprecation")
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /**
     * 选择框形状（鼠标指向时的轮廓线，也用于交互检测）
     */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(POSE) == BbqPose.VERTICAL) {
            return SHAPE_VERTICAL;
        } else {
            return switch (state.getValue(FACING)) {
                case NORTH -> SHAPE_TILTED_NORTH;
                case SOUTH -> SHAPE_TILTED_SOUTH;
                case WEST -> SHAPE_TILTED_WEST;
                case EAST -> SHAPE_TILTED_EAST;
                default -> SHAPE_VERTICAL;
            };
        }
    }

    /**
     * ★★★ 碰撞箱形状 - 返回空，让玩家和实体可以穿过 ★★★
     */
    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_EMPTY;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        boolean isWaterLogged = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;

        BbqPose pose;
        Direction facing;

        if (clickedFace == Direction.UP) {
            // 放在方块顶部 -> 竖直姿态
            pose = BbqPose.VERTICAL;
            facing = context.getHorizontalDirection().getOpposite();
        } else if (clickedFace == Direction.DOWN) {
            // 放在方块底部 -> 竖直姿态（倒挂，但我们简化为竖直）
            pose = BbqPose.VERTICAL;
            facing = context.getHorizontalDirection().getOpposite();
        } else {
            // 放在方块侧面 -> 倾斜姿态
            pose = BbqPose.TILTED;
            facing = clickedFace.getOpposite(); // 朝向玩家
        }

        return defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, isWaterLogged)
                .setValue(FACING, facing)
                .setValue(POSE, pose);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(POSE) == BbqPose.VERTICAL) {
            // 竖直姿态：需要下方有支撑
            return canSupportCenter(level, pos.below(), Direction.UP);
        } else {
            // 倾斜姿态：需要背后有支撑
            Direction facing = state.getValue(FACING);
            BlockPos supportPos = pos.relative(facing);
            return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing.getOpposite());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
                                  LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        if (!this.canSurvive(state, level, currentPos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof BbqStickBlockEntity bbqStickBE) {
            ItemStack heldItem = player.getItemInHand(hand);

            if (player.isShiftKeyDown() && heldItem.isEmpty()) {
                // Shift + 空手：拾取整个签子
                ItemStack stickItem = bbqStickBE.createItemStack();
                if (!player.getInventory().add(stickItem)) {
                    player.drop(stickItem, false);
                }
                level.removeBlock(pos, false);
                return InteractionResult.CONSUME;
            }

            // 可以在这里添加更多交互逻辑，比如添加/移除物品
        }

        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new ArrayList<>();
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof BbqStickBlockEntity bbqStickBE) {
            drops.add(bbqStickBE.createItemStack());
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level,
                                       BlockPos pos, Player player) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof BbqStickBlockEntity bbqStickBE) {
            return bbqStickBE.createItemStack();
        }
        return new ItemStack(ModItems.BBQ_STICK.get());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BbqStickBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED)
                ? Fluids.WATER.getSource(false)
                : super.getFluidState(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
