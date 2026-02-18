package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.cutt_promix.hqbdh_user_defined.blockentity.LongAnShanWorkBlockEntity;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.jetbrains.annotations.Nullable;

/**
 * 带烧烤签的案山工作台
 * - 5个物品槽位，无GUI交互
 * - 右键放置/取出物品
 * - 第6次右击完成并获得烧烤签
 * - 支持朝向状态（正面朝向玩家）
 */
public class LongAnShanWorkBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

    public LongAnShanWorkBlock(Properties properties) {
        super(properties);
        // 默认朝北
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 【修改】方块正面朝向玩家（FACING = 玩家面对的方向）
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LongAnShanWorkBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof LongAnShanWorkBlockEntity blockEntity)) {
            return InteractionResult.PASS;
        }

        ItemStack heldItem = player.getItemInHand(hand);

        // 潜行+空手 = 取出模式
        if (player.isShiftKeyDown() && heldItem.isEmpty()) {
            return handleTakeItem(level, pos, player, blockEntity, state);
        }

        // 正常模式 = 放入物品
        return handlePutItem(level, pos, player, hand, blockEntity, heldItem, state);
    }

    /**
     * 处理放入物品
     */
    private InteractionResult handlePutItem(Level level, BlockPos pos, Player player,
                                            InteractionHand hand, LongAnShanWorkBlockEntity blockEntity,
                                            ItemStack heldItem, BlockState state) {
        int emptySlot = blockEntity.getFirstEmptySlot();

        // 如果还有空槽位，放入物品
        if (emptySlot != -1) {
            if (!heldItem.isEmpty()) {
                ItemStack toPlace = heldItem.copy();
                toPlace.setCount(1);
                blockEntity.setSlotItem(emptySlot, toPlace);

                if (!player.isCreative()) {
                    heldItem.shrink(1);
                }

                player.displayClientMessage(
                        Component.literal("§a放入槽位 " + (emptySlot + 1) + "/" + BbqStickItem.MAX_SLOTS),
                        true
                );
            } else {
                player.displayClientMessage(
                        Component.literal("§e手持物品放入，潜行+空手取出"),
                        true
                );
            }
            return InteractionResult.CONSUME;
        }

        // 所有槽位已满，第6次右击 = 完成制作
        return finishAndGiveBbqStick(level, pos, player, blockEntity, state);
    }

    /**
     * 处理取出物品
     */
    private InteractionResult handleTakeItem(Level level, BlockPos pos, Player player,
                                             LongAnShanWorkBlockEntity blockEntity, BlockState state) {
        int lastSlot = blockEntity.getLastFilledSlot();

        if (lastSlot != -1) {
            // 取出最后一个物品
            ItemStack takenItem = blockEntity.getSlotItem(lastSlot).copy();
            blockEntity.setSlotItem(lastSlot, ItemStack.EMPTY);

            if (!player.addItem(takenItem)) {
                // 背包满了，掉落物品
                level.addFreshEntity(new ItemEntity(level,
                        pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, takenItem));
            }

            player.displayClientMessage(
                    Component.literal("§c取出物品，剩余 " + blockEntity.getItemCount() + " 个"),
                    true
            );
            return InteractionResult.CONSUME;
        }

        // 没有物品了，返回空烧烤签并恢复方块
        return finishAndGiveEmptyBbqStick(level, pos, player, state);
    }

    /**
     * 完成制作，给予带物品的烧烤签
     */
    private InteractionResult finishAndGiveBbqStick(Level level, BlockPos pos, Player player,
                                                    LongAnShanWorkBlockEntity blockEntity, BlockState state) {
        // 创建烧烤签物品
        ItemStack bbqStick = new ItemStack(ModItems.BBQ_STICK.get());

        // 复制槽位物品到烧烤签的NBT
        for (int i = 0; i < BbqStickItem.MAX_SLOTS; i++) {
            ItemStack slotItem = blockEntity.getSlotItem(i);
            if (!slotItem.isEmpty()) {
                BbqStickItem.setSlotItem(bbqStick, i, slotItem.copy());
            }
        }

        // 给予玩家
        if (!player.addItem(bbqStick)) {
            level.addFreshEntity(new ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, bbqStick));
        }

        // 先清空BlockEntity的槽位，防止onRemove时再次掉落
        for (int i = 0; i < BbqStickItem.MAX_SLOTS; i++) {
            blockEntity.setSlotItemWithoutUpdate(i, ItemStack.EMPTY);
        }

        // 变回普通工作台，保持朝向
        Direction facing = state.getValue(FACING);
        level.setBlock(pos, ModBlocks.AN_SHAN_WORK_BLOCK.get().defaultBlockState()
                .setValue(AnShanWorkBlock.FACING, facing), 3);

        player.displayClientMessage(
                Component.literal("§6获得烧烤签！"),
                true
        );

        return InteractionResult.CONSUME;
    }

    /**
     * 返回空烧烤签
     */
    private InteractionResult finishAndGiveEmptyBbqStick(Level level, BlockPos pos, Player player, BlockState state) {
        ItemStack bbqStick = new ItemStack(ModItems.BBQ_STICK.get());

        if (!player.addItem(bbqStick)) {
            level.addFreshEntity(new ItemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, bbqStick));
        }

        // 变回普通工作台，保持朝向
        Direction facing = state.getValue(FACING);
        level.setBlock(pos, ModBlocks.AN_SHAN_WORK_BLOCK.get().defaultBlockState()
                .setValue(AnShanWorkBlock.FACING, facing), 3);

        player.displayClientMessage(
                Component.literal("§7获得空烧烤签"),
                true
        );

        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        // 只有当方块真正被破坏（不是转换为另一个方块）时才掉落物品
        if (!state.is(newState.getBlock()) && !newState.is(ModBlocks.AN_SHAN_WORK_BLOCK.get())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof LongAnShanWorkBlockEntity blockEntity) {
                // 检查是否有物品需要掉落
                boolean hasItems = false;
                for (int i = 0; i < BbqStickItem.MAX_SLOTS; i++) {
                    ItemStack item = blockEntity.getSlotItem(i);
                    if (!item.isEmpty()) {
                        hasItems = true;
                        level.addFreshEntity(new ItemEntity(level,
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, item));
                    }
                }
                // 只有当有物品时才掉落空烧烤签
                if (hasItems) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            new ItemStack(ModItems.BBQ_STICK.get())));
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
