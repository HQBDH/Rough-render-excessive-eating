package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.cutt_promix.hqbdh_user_defined.blockentity.KaojiaBlockEntity;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.cutt_promix.hqbdh_user_defined.client.SelectionHandler;
import org.cutt_promix.hqbdh_user_defined.client.particle.ModParticles;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.cutt_promix.hqbdh_user_defined.util.SeasoningType;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class KaojiaZongBlock extends Block implements EntityBlock {

    // ==================== 连接类型枚举 ====================
    public enum PortType {
        NONE,
        NORMAL,
        SPECIAL,
        POTENTIAL_NORMAL,
        POTENTIAL_SPECIAL
    }

    // ==================== 形状类型枚举 ====================
    public enum ShapeType implements StringRepresentable {
        ZONG("zong", false, PortType.NONE, PortType.NONE, PortType.NONE, PortType.NONE),
        T_KUANG("t_kuang", false, PortType.NORMAL, PortType.NORMAL, PortType.NONE, PortType.NORMAL),
        STRIGHT_KUANG_WANG("stright_kuang_wang", false, PortType.NORMAL, PortType.NORMAL, PortType.NONE, PortType.NONE),
        GUAI_KUANG_WANG("guai_kuang_wang", false, PortType.NORMAL, PortType.NONE, PortType.NONE, PortType.NORMAL),
        TEN_KUANG("ten_kuang", false, PortType.NORMAL, PortType.NORMAL, PortType.NORMAL, PortType.NORMAL),
        WAN_KUANG_2("wan_kuang_2", false, PortType.NONE, PortType.NONE, PortType.NONE, PortType.NORMAL),
        STRIGHT_WANG("stright_wang", true, PortType.SPECIAL, PortType.SPECIAL, PortType.NONE, PortType.SPECIAL),
        QUAN_WANG("quan_wang", true, PortType.SPECIAL, PortType.SPECIAL, PortType.SPECIAL, PortType.SPECIAL),
        GUAI_WANG("guai_wang", true, PortType.SPECIAL, PortType.NONE, PortType.NONE, PortType.SPECIAL);

        private final String name;
        private final boolean isSpecialShape;
        private final EnumMap<Direction, PortType> ports;

        ShapeType(String name, boolean isSpecialShape, PortType north, PortType south, PortType east, PortType west) {
            this.name = name;
            this.isSpecialShape = isSpecialShape;
            this.ports = new EnumMap<>(Direction.class);
            this.ports.put(Direction.NORTH, north);
            this.ports.put(Direction.SOUTH, south);
            this.ports.put(Direction.EAST, east);
            this.ports.put(Direction.WEST, west);
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean isSpecialShape() {
            return isSpecialShape;
        }

        public PortType getPort(Direction dir, int rotation) {
            Direction actualDir = rotateDirectionBack(dir, rotation);
            return ports.getOrDefault(actualDir, PortType.NONE);
        }

        public int getPortCount() {
            int count = 0;
            for (PortType type : ports.values()) {
                if (type != PortType.NONE) count++;
            }
            return count;
        }

        public boolean canFitIn(Map<Direction, PortType> availablePorts, int rotation, boolean isSpecialMode) {
            if (isSpecialMode != this.isSpecialShape && this != ZONG) {
                return false;
            }

            for (Direction dir : Direction.Plane.HORIZONTAL) {
                PortType myPort = getPort(dir, rotation);
                PortType neighborPort = availablePorts.getOrDefault(dir, PortType.NONE);

                if (myPort == PortType.NORMAL) {
                    if (!canConnectNormal(neighborPort)) return false;
                } else if (myPort == PortType.SPECIAL) {
                    if (!canConnectSpecial(neighborPort)) return false;
                }
                if (myPort == PortType.NONE) {
                    if (neighborPort == PortType.NORMAL || neighborPort == PortType.SPECIAL) {
                        return false;
                    }
                }
            }
            return true;
        }

        private boolean canConnectNormal(PortType neighborPort) {
            return neighborPort == PortType.NORMAL || neighborPort == PortType.POTENTIAL_NORMAL;
        }

        private boolean canConnectSpecial(PortType neighborPort) {
            return neighborPort == PortType.SPECIAL || neighborPort == PortType.POTENTIAL_SPECIAL;
        }

        public int getMatchScore(Map<Direction, PortType> availablePorts, int rotation, boolean isSpecialMode) {
            if (!canFitIn(availablePorts, rotation, isSpecialMode)) {
                return -1;
            }

            int score = 0;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                PortType myPort = getPort(dir, rotation);
                PortType neighborPort = availablePorts.getOrDefault(dir, PortType.NONE);

                if (myPort == PortType.NORMAL) {
                    if (neighborPort == PortType.NORMAL) score += 20;
                    else if (neighborPort == PortType.POTENTIAL_NORMAL) score += 10;
                } else if (myPort == PortType.SPECIAL) {
                    if (neighborPort == PortType.SPECIAL) score += 20;
                    else if (neighborPort == PortType.POTENTIAL_SPECIAL) score += 10;
                }
            }
            return score;
        }

        private static Direction rotateDirectionBack(Direction dir, int rotation) {
            Direction result = dir;
            for (int i = 0; i < (4 - rotation) % 4; i++) {
                result = result.getClockWise();
            }
            return result;
        }
    }

    // ==================== 方块状态属性 ====================
    public static final EnumProperty<ShapeType> SHAPE = EnumProperty.create("shape", ShapeType.class);
    public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 3);
    public static final BooleanProperty SPECIAL = BooleanProperty.create("special");

    private static final VoxelShape SHAPE_AABB = Block.box(0, 0, 0, 16, 13, 16);

    private static final Direction[] PRIMARY_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    public KaojiaZongBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SHAPE, ShapeType.ZONG)
                .setValue(ROTATION, 0)
                .setValue(SPECIAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, ROTATION, SPECIAL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_AABB;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KaojiaBlockEntity(pos, state);
    }

    // ==================== Tick处理 - 用于烹饪 ====================
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type == ModBlockEntities.KAOJIA_ZONG.get()) {
            return (lvl, pos, st, be) -> {
                if (be instanceof KaojiaBlockEntity kaojia) {
                    KaojiaBlockEntity.tick(lvl, pos, st, kaojia);
                }
            };
        }
        return null;
    }

    // ==================== 放置逻辑 ====================
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();

        boolean shouldBeSpecial = checkSurroundedByKaojia(level, pos);

        BlockState state = this.defaultBlockState().setValue(SPECIAL, shouldBeSpecial);

        return selectBestShapeAndRotation(level, pos, state);
    }

    private boolean checkSurroundedByKaojia(Level level, BlockPos center) {
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos checkPos = center.offset(dx, 0, dz);
                if (level.getBlockState(checkPos).getBlock() instanceof KaojiaZongBlock) {
                    count++;
                }
            }
        }
        return count >= 8;
    }

    // ==================== 邻居更新 ====================
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!level.isClientSide() && direction.getAxis().isHorizontal()) {
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.scheduleTick(pos, this, 1);
            }
        }
        return state;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        BlockState newState = selectBestShapeAndRotation(level, pos, state);
        if (newState != state) {
            level.setBlock(pos, newState, 3);
        }
        performSecondOrderUpdate(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                BlockPos neighborPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, neighborPos, isMoving);

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            boolean shouldBeSpecial = checkSurroundedByKaojia(level, pos);
            if (shouldBeSpecial && !state.getValue(SPECIAL)) {
                state = state.setValue(SPECIAL, true);
                level.setBlock(pos, state, 2);
            }

            serverLevel.scheduleTick(pos, this, 1);
        }
    }

    private void performSecondOrderUpdate(Level level, BlockPos center) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        Set<BlockPos> updated = new HashSet<>();
        updated.add(center);

        for (Direction dir : PRIMARY_DIRECTIONS) {
            BlockPos neighborPos = center.relative(dir);
            if (updated.contains(neighborPos)) continue;

            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.getBlock() instanceof KaojiaZongBlock) {
                BlockState newState = selectBestShapeAndRotation(level, neighborPos, neighborState);
                if (newState != neighborState) {
                    level.setBlock(neighborPos, newState, 3);
                    updated.add(neighborPos);
                }
            }
        }

        List<BlockPos> firstPhaseUpdated = new ArrayList<>(updated);
        for (BlockPos firstPos : firstPhaseUpdated) {
            if (firstPos.equals(center)) continue;
            for (Direction dir : PRIMARY_DIRECTIONS) {
                BlockPos secondPos = firstPos.relative(dir);
                if (updated.contains(secondPos)) continue;

                BlockState secondState = level.getBlockState(secondPos);
                if (secondState.getBlock() instanceof KaojiaZongBlock) {
                    BlockState newState = selectBestShapeAndRotation(level, secondPos, secondState);
                    if (newState != secondState) {
                        level.setBlock(secondPos, newState, 3);
                        updated.add(secondPos);
                    }
                }
            }
        }
    }

    private BlockState selectBestShapeAndRotation(Level level, BlockPos pos, BlockState currentState) {
        boolean isSpecialMode = currentState.getValue(SPECIAL);

        Map<Direction, PortType> availablePorts = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            availablePorts.put(dir, getNeighborPortType(level, pos, dir, isSpecialMode));
        }

        int connectionCount = 0;
        for (PortType pt : availablePorts.values()) {
            if (pt != PortType.NONE) connectionCount++;
        }

        if (connectionCount == 0) {
            return currentState.setValue(SHAPE, ShapeType.ZONG).setValue(ROTATION, 0);
        }

        ShapeType bestShape = ShapeType.ZONG;
        int bestRotation = 0;
        int bestScore = -1;

        for (ShapeType shape : ShapeType.values()) {
            if (shape != ShapeType.ZONG && shape.isSpecialShape() != isSpecialMode) {
                continue;
            }

            for (int rotation = 0; rotation < 4; rotation++) {
                int score = shape.getMatchScore(availablePorts, rotation, isSpecialMode);
                if (score > bestScore) {
                    bestScore = score;
                    bestShape = shape;
                    bestRotation = rotation;
                }
            }
        }

        return currentState.setValue(SHAPE, bestShape).setValue(ROTATION, bestRotation);
    }

    private PortType getNeighborPortType(Level level, BlockPos pos, Direction direction, boolean isSpecialMode) {
        BlockPos neighborPos = pos.relative(direction);
        BlockState neighborState = level.getBlockState(neighborPos);

        if (!(neighborState.getBlock() instanceof KaojiaZongBlock)) {
            return PortType.NONE;
        }

        ShapeType neighborShape = neighborState.getValue(SHAPE);
        int neighborRotation = neighborState.getValue(ROTATION);
        boolean neighborSpecial = neighborState.getValue(SPECIAL);
        Direction towardsMe = direction.getOpposite();

        if (neighborShape == ShapeType.ZONG) {
            if (isSpecialMode && neighborSpecial) {
                return PortType.POTENTIAL_SPECIAL;
            } else if (!isSpecialMode && !neighborSpecial) {
                return PortType.POTENTIAL_NORMAL;
            }
            return PortType.NONE;
        }

        PortType actualPort = neighborShape.getPort(towardsMe, neighborRotation);

        if (isSpecialMode && actualPort == PortType.NORMAL) return PortType.NONE;
        if (!isSpecialMode && actualPort == PortType.SPECIAL) return PortType.NONE;

        return actualPort;
    }

    // ==================== 交互逻辑 ====================
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {

        ItemStack heldItem = player.getItemInHand(hand);

        // 作者手杖交互
        if (heldItem.getItem() == ModItems.AUTHOR_STICK.get()) {
            if (SelectionHandler.isInSelectionMode(player)) {
                if (!level.isClientSide()) {
                    return handleSelectionClick(level, pos, player);
                }
                return InteractionResult.SUCCESS;
            }

            if (!level.isClientSide()) {
                if (player.isShiftKeyDown()) {
                    ShapeType currentShape = state.getValue(SHAPE);
                    boolean isSpecial = state.getValue(SPECIAL);
                    ShapeType nextShape = getNextValidShape(currentShape, isSpecial);
                    level.setBlock(pos, state.setValue(SHAPE, nextShape), 3);
                } else {
                    int currentRotation = state.getValue(ROTATION);
                    int newRotation = (currentRotation + 1) % 4;
                    level.setBlock(pos, state.setValue(ROTATION, newRotation), 3);
                }
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.scheduleTick(pos, this, 1);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 剪刀：重置并切换模式
        if (heldItem.getItem() == Items.SHEARS) {
            if (!level.isClientSide()) {
                boolean currentSpecial = state.getValue(SPECIAL);
                BlockState newState = state
                        .setValue(SHAPE, ShapeType.ZONG)
                        .setValue(SPECIAL, !currentSpecial);
                level.setBlock(pos, newState, 3);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.scheduleTick(pos, this, 1);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 调味料交互
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof KaojiaBlockEntity kaojia) {
            ItemStack displayItem = kaojia.getDisplayItem();

            // 只有顶面交互才处理物品
            Direction hitFace = hit.getDirection();

            // 调味料交互 - 任何面都可以
            if (!displayItem.isEmpty() && !heldItem.isEmpty()) {
                SeasoningType seasoning = SeasoningType.fromItem(heldItem.getItem());
                if (seasoning != SeasoningType.NONE) {
                    if (!level.isClientSide()) {
                        if (kaojia.applySeasoning(seasoning)) {
                            if (!player.isCreative()) {
                                heldItem.shrink(1);
                                // 铀类调味料不返还玻璃瓶（它们是固体物品，不是瓶装液体）
                                if (!seasoning.requiresAlexsCaves()) {
                                    ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                                    if (!player.getInventory().add(bottle)) {
                                        player.drop(bottle, false);
                                    }
                                }
                            }
                            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                            player.displayClientMessage(
                                    net.minecraft.network.chat.Component.translatable("message.hqbdh_user_defined.seasoning_added_1",
                                                    getSeasoningDisplayName(seasoning))
                                            .withStyle(net.minecraft.ChatFormatting.GREEN),
                                    true
                            );
                        } else {
                            player.displayClientMessage(
                                    net.minecraft.network.chat.Component.translatable("message.hqbdh_user_defined.seasoning_duplicate_1")
                                            .withStyle(net.minecraft.ChatFormatting.YELLOW),
                                    true
                            );
                        }
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide());
                }
            }

            // 顶面物品交互
            if (hitFace == Direction.UP) {
                if (level.isClientSide()) {
                    return InteractionResult.SUCCESS;
                }

                // 放置物品
                if (!heldItem.isEmpty() && !(heldItem.getItem() instanceof BlockItem)) {
                    if (displayItem.isEmpty()) {
                        ItemStack toPlace = heldItem.copy();
                        toPlace.setCount(1);
                        kaojia.setDisplayItem(toPlace, player.getDirection());
                        if (!player.isCreative()) {
                            heldItem.shrink(1);
                        }
                        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
                        return InteractionResult.CONSUME;
                    }
                }

                // 取出物品
                if (heldItem.isEmpty() && !displayItem.isEmpty()) {
                    ItemStack taken = kaojia.takeDisplayItem();
                    if (!taken.isEmpty()) {
                        if (!player.getInventory().add(taken)) {
                            ItemEntity itemEntity = new ItemEntity(level,
                                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, taken);
                            level.addFreshEntity(itemEntity);
                        }
                        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
                    }
                    return InteractionResult.CONSUME;
                }
            }
        }

        return InteractionResult.PASS;
    }

    /**
     * 获取调味料显示名称
     */
    private String getSeasoningDisplayName(SeasoningType type) {
        return switch (type) {
            case OIL -> "香油";
            case RED_OIL -> "红油";
            case CUMIN -> "孜然";
            case SOY_SAUCE -> "酱油";
            case CHILI_POWDER -> "辣椒粉";
            case URANIUM -> "铀";
            case URANIUM_SHARD -> "铀碎片";
            default -> type.getName();
        };
    }

    private InteractionResult handleSelectionClick(Level level, BlockPos pos, Player player) {
        BlockPos firstPos = SelectionHandler.getFirstPos(player);

        if (firstPos == null) {
            SelectionHandler.setFirstPos(player, pos);
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("§a已选择第一个烤架，请右击第二个"),
                    true
            );
        } else {
            if (firstPos.getY() == pos.getY()) {
                applySpecialModeToArea(level, firstPos, pos);
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§e已将区域转为特殊连接模式"),
                        true
                );
            } else {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§c两个烤架必须在同一高度！"),
                        true
                );
            }
            SelectionHandler.clearSelection(player);
        }
        return InteractionResult.CONSUME;
    }

    private void applySpecialModeToArea(Level level, BlockPos pos1, BlockPos pos2) {
        int minX = Math.min(pos1.getX(), pos2.getX());
        int maxX = Math.max(pos1.getX(), pos2.getX());
        int minZ = Math.min(pos1.getZ(), pos2.getZ());
        int maxZ = Math.max(pos1.getZ(), pos2.getZ());
        int y = pos1.getY();

        List<BlockPos> toUpdate = new ArrayList<>();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos checkPos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(checkPos);
                if (state.getBlock() instanceof KaojiaZongBlock) {
                    level.setBlock(checkPos, state.setValue(SPECIAL, true), 2);
                    toUpdate.add(checkPos);
                }
            }
        }

        for (BlockPos updatePos : toUpdate) {
            BlockState state = level.getBlockState(updatePos);
            BlockState newState = selectBestShapeAndRotation(level, updatePos, state);
            if (newState != state) {
                level.setBlock(updatePos, newState, 3);
            }
        }

        for (BlockPos updatePos : toUpdate) {
            performSecondOrderUpdate(level, updatePos);
        }
    }

    private ShapeType getNextValidShape(ShapeType current, boolean isSpecial) {
        ShapeType[] shapes = ShapeType.values();
        int startIndex = current.ordinal();

        for (int i = 1; i <= shapes.length; i++) {
            ShapeType next = shapes[(startIndex + i) % shapes.length];
            if (next == ShapeType.ZONG || next.isSpecialShape() == isSpecial) {
                return next;
            }
        }
        return ShapeType.ZONG;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof KaojiaBlockEntity kaojia) {
                ItemStack displayItem = kaojia.getDisplayItem();
                if (!displayItem.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, displayItem));
                }
            }
            if (level instanceof ServerLevel serverLevel) {
                for (Direction dir : PRIMARY_DIRECTIONS) {
                    BlockPos neighborPos = pos.relative(dir);
                    if (level.getBlockState(neighborPos).getBlock() instanceof KaojiaZongBlock) {
                        serverLevel.scheduleTick(neighborPos, this, 1);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    // ==================== 【新增】客户端粒子效果 ====================
    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // 仅客户端执行
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof KaojiaBlockEntity kaojia) {
            // 只有放置了物品时才产生烟雾
            if (!kaojia.getDisplayItem().isEmpty()) {
                double x = pos.getX() + 0.5;
                double y = pos.getY() + 0.85; // 烤架顶部稍上方
                double z = pos.getZ() + 0.5;

                // 生成自定义烟雾粒子（HotPotSteam）
                for (int i = 0; i < 2; i++) {
                    double offsetX = (random.nextDouble() - 0.5) * 0.6;
                    double offsetZ = (random.nextDouble() - 0.5) * 0.6;

                    level.addParticle(
                            ModParticles.HOT_POT_STEAM.get(),
                            x + offsetX,
                            y + random.nextDouble() * 0.1,
                            z + offsetZ,
                            0.0,  // xSpeed
                            0.01, // ySpeed (缓慢上升)
                            0.0   // zSpeed
                    );
                }

                // 额外添加一些小烟雾粒子增加层次感
                if (random.nextInt(3) == 0) {
                    level.addParticle(
                            ParticleTypes.SMOKE,
                            x + (random.nextDouble() - 0.5) * 0.4,
                            y + 0.1,
                            z + (random.nextDouble() - 0.5) * 0.4,
                            0.0, 0.02, 0.0
                    );
                }

                // 如果正在烹饪，增加更多粒子效果
                if (kaojia.isCooking()) {
                    for (int i = 0; i < 3; i++) {
                        double offsetX = (random.nextDouble() - 0.5) * 0.5;
                        double offsetZ = (random.nextDouble() - 0.5) * 0.5;

                        level.addParticle(
                                ModParticles.HOT_POT_STEAM.get(),
                                x + offsetX,
                                y + random.nextDouble() * 0.15,
                                z + offsetZ,
                                (random.nextDouble() - 0.5) * 0.002,
                                0.015 + random.nextDouble() * 0.01,
                                (random.nextDouble() - 0.5) * 0.002
                        );
                    }

                    // 烹饪时偶尔出现火星
                    if (random.nextInt(5) == 0) {
                        level.addParticle(
                                ParticleTypes.LAVA,
                                x + (random.nextDouble() - 0.5) * 0.3,
                                y,
                                z + (random.nextDouble() - 0.5) * 0.3,
                                0.0, 0.0, 0.0
                        );
                    }
                }
            }
        }
    }

    // ==================== 红石信号输出 ====================
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof KaojiaBlockEntity kaojia) {
            if (kaojia.getDisplayItem().isEmpty()) {
                return 0;
            }
            if (kaojia.isCooking()) {
                return 7; // 正在烹饪
            }
            if (kaojia.hasAnySeasoning()) {
                return 12; // 有调味料
            }
            return 15; // 有物品
        }
        return 0;
    }

    private int directionToRotation(Direction dir) {
        return switch (dir) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }
}
