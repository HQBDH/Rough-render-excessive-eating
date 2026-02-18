package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.cutt_promix.hqbdh_user_defined.blockentity.LongAnShanWorkBlockEntity;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.item.JiaoziItem;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

/**
 * 案山工作台方块
 * 放置木棍或烧烤签后变成 LongAnShanWorkBlock
 * 支持朝向（正面朝向玩家放置）
 *
 * ===== 新增饺子制作流程 =====
 * 1. 手持小麦(wheat)右击 → 进入"已放面粉"状态 (jiaozi_stage=1)
 * 2. 手持水桶(water_bucket)右击 → 进入"已和面"状态 (jiaozi_stage=2)，返还空桶
 * 3. 手持任意物品右击 → 弹出"xxx生饺子"物品 (jiaozi_stage归零)
 */
public class AnShanWorkBlock extends Block {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /**
     * 饺子制作阶段：
     * 0 = 初始（未开始制作饺子）
     * 1 = 已放入小麦
     * 2 = 已加入水（可以放入馅料）
     */
    public static final IntegerProperty JIAOZI_STAGE = IntegerProperty.create("jiaozi_stage", 0, 2);

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public AnShanWorkBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(JIAOZI_STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, JIAOZI_STAGE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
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

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack heldItem = player.getItemInHand(hand);
        int jiaoziStage = state.getValue(JIAOZI_STAGE);

        // ===== 饺子制作流程 =====

        // 阶段0 → 放入小麦 → 进入阶段1
        if (jiaoziStage == 0 && heldItem.getItem() == Items.WHEAT) {
            if (!level.isClientSide()) {
                if (!player.isCreative()) {
                    heldItem.shrink(1);
                }
                level.setBlock(pos, state.setValue(JIAOZI_STAGE, 1), 3);
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 阶段1 → 使用水桶 → 进入阶段2，返还空桶
        if (jiaoziStage == 1 && heldItem.getItem() == Items.WATER_BUCKET) {
            if (!level.isClientSide()) {
                if (!player.isCreative()) {
                    // 水桶变空桶
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                level.setBlock(pos, state.setValue(JIAOZI_STAGE, 2), 3);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 阶段2 → 放入任意物品作为馅料 → 弹出生饺子
        if (jiaoziStage == 2 && !heldItem.isEmpty()) {
            if (!level.isClientSide()) {
                // 取出一份馅料
                ItemStack fillingItem = heldItem.copy();
                fillingItem.setCount(1);

                // 创建生饺子
                ItemStack rawJiaozi = JiaoziItem.createRawJiaozi(fillingItem);

                // 消耗馅料
                if (!player.isCreative()) {
                    heldItem.shrink(1);
                }

                // 弹出生饺子
                double x = pos.getX() + 0.5;
                double y = pos.getY() + 1.0;
                double z = pos.getZ() + 0.5;
                ItemEntity itemEntity = new ItemEntity(level, x, y, z, rawJiaozi);
                itemEntity.setDefaultPickUpDelay();
                level.addFreshEntity(itemEntity);

                // 重置阶段
                level.setBlock(pos, state.setValue(JIAOZI_STAGE, 0), 3);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // ===== 原有逻辑：木棍或烧烤签 =====
        if (jiaoziStage == 0) {
            if (heldItem.getItem() == Items.STICK || heldItem.getItem() == ModItems.BBQ_STICK.get()) {
                if (!level.isClientSide()) {
                    Direction facing = state.getValue(FACING);
                    BlockState newState = ModBlocks.LONG_AN_SHAN_WORK_BLOCK.get().defaultBlockState()
                            .setValue(LongAnShanWorkBlock.FACING, facing);
                    level.setBlock(pos, newState, 3);

                    if (heldItem.getItem() == ModItems.BBQ_STICK.get()) {
                        var blockEntity = level.getBlockEntity(pos);
                        if (blockEntity instanceof LongAnShanWorkBlockEntity longBlock) {
                            for (int i = 0; i < BbqStickItem.MAX_SLOTS; i++) {
                                ItemStack slotItem = BbqStickItem.getSlotItem(heldItem, i);
                                longBlock.setSlotItem(i, slotItem);
                            }
                        }
                    }

                    if (!player.isCreative()) {
                        heldItem.shrink(1);
                    }
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }

        return InteractionResult.PASS;
    }
}