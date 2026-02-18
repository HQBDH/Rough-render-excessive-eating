package org.cutt_promix.hqbdh_user_defined.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.blockentity.HotPotBlockEntity;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.cutt_promix.hqbdh_user_defined.client.particle.ModParticles;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public abstract class AbstractHotPotBlock extends Block implements EntityBlock {

    // ========== Tag 定义 ==========
    public static final TagKey<Block> HOT_POT_BLOCKS = BlockTags.create(
            new ResourceLocation(Hqbdh_user_defined.MODID, "hot_pot_blocks")
    );

    private static final Direction[] HORIZONTAL_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    // ========== 六个方向的方块状态属性 ==========
    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");
    public static final BooleanProperty UP = BooleanProperty.create("up");

    // ========== 碰撞箱定义 ==========
    private static final VoxelShape SHAPE_NORTH_FULL = Block.box(0, 0, 0, 16, 16, 1);
    private static final VoxelShape SHAPE_SOUTH_FULL = Block.box(0, 0, 15, 16, 16, 16);
    private static final VoxelShape SHAPE_EAST_FULL = Block.box(15, 0, 0, 16, 16, 16);
    private static final VoxelShape SHAPE_WEST_FULL = Block.box(0, 0, 0, 1, 16, 16);
    private static final VoxelShape SHAPE_DOWN = Block.box(0, 0, 0, 16, 1, 16);

    private static final VoxelShape SHAPE_NORTH_HALF = Block.box(0, 0, 0, 16, 10, 1);
    private static final VoxelShape SHAPE_SOUTH_HALF = Block.box(0, 0, 15, 16, 10, 16);
    private static final VoxelShape SHAPE_EAST_HALF = Block.box(15, 0, 0, 16, 10, 16);
    private static final VoxelShape SHAPE_WEST_HALF = Block.box(0, 0, 0, 1, 10, 16);

    private static final VoxelShape[] VISUAL_SHAPE_CACHE = new VoxelShape[32];
    private static final VoxelShape[][] COLLISION_SHAPE_CACHE = new VoxelShape[32][2];

    static {
        for (int i = 0; i < 32; i++) {
            VoxelShape visual = Shapes.empty();
            if ((i & 1) != 0) visual = Shapes.or(visual, SHAPE_NORTH_FULL);
            if ((i & 2) != 0) visual = Shapes.or(visual, SHAPE_SOUTH_FULL);
            if ((i & 4) != 0) visual = Shapes.or(visual, SHAPE_EAST_FULL);
            if ((i & 8) != 0) visual = Shapes.or(visual, SHAPE_WEST_FULL);
            if ((i & 16) != 0) visual = Shapes.or(visual, SHAPE_DOWN);

            // ===== 修改：当所有面都被包围时（index=0），不再回退到完整方块 =====
            VISUAL_SHAPE_CACHE[i] = visual; // 直接使用计算结果，空就是空

            COLLISION_SHAPE_CACHE[i][0] = visual; // 非顶层碰撞箱 = 视觉形状

            VoxelShape topCollision = Shapes.empty();
            if ((i & 1) != 0) topCollision = Shapes.or(topCollision, SHAPE_NORTH_HALF);
            if ((i & 2) != 0) topCollision = Shapes.or(topCollision, SHAPE_SOUTH_HALF);
            if ((i & 4) != 0) topCollision = Shapes.or(topCollision, SHAPE_EAST_HALF);
            if ((i & 8) != 0) topCollision = Shapes.or(topCollision, SHAPE_WEST_HALF);
            if ((i & 16) != 0) topCollision = Shapes.or(topCollision, SHAPE_DOWN);

            COLLISION_SHAPE_CACHE[i][1] = topCollision; // 顶层碰撞箱也不回退
        }
    }

    public AbstractHotPotBlock(Properties properties) {
        super(properties.noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, true)
                .setValue(SOUTH, true)
                .setValue(EAST, true)
                .setValue(WEST, true)
                .setValue(DOWN, true)
                .setValue(UP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, DOWN, UP);
    }

    // ========== 混合系统标记 ==========
    public boolean canMixWithSpicy() {
        return false;
    }

    public boolean isSpicyPot() {
        return false;
    }

    public boolean isMixedPot() {
        return false;
    }

    // ========== 放置逻辑 ==========
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return calculateState(this.defaultBlockState(), level, pos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            checkAndHandleMixing(level, pos);
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            triggerSecondOrderUpdate(level, pos);
            notifyNeighborLayerChange(level, pos);
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, RandomSource random) {
        checkAndHandleMixing(level, pos);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof HotPotBlockEntity hotPot) {
                if (!hotPot.getStack1().isEmpty()) {
                    Block.popResource(level, pos, hotPot.getStack1());
                }
                if (!hotPot.getStack2().isEmpty()) {
                    Block.popResource(level, pos, hotPot.getStack2());
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
            if (!level.isClientSide) {
                triggerSecondOrderUpdate(level, pos);
                notifyNeighborLayerChange(level, pos);
            }
        }
    }

    // ========== 混合逻辑 ==========
    public static void checkAndHandleMixing(Level level, BlockPos pos) {
        if (level.isClientSide) return;

        BlockState centerState = level.getBlockState(pos);
        if (!(centerState.getBlock() instanceof AbstractHotPotBlock)) return;

        List<BlockPos> toCheck = new ArrayList<>();
        toCheck.add(pos);
        for (Direction dir : HORIZONTAL_DIRECTIONS) {
            toCheck.add(pos.relative(dir));
        }

        for (BlockPos checkPos : toCheck) {
            BlockState checkState = level.getBlockState(checkPos);
            if (!(checkState.getBlock() instanceof AbstractHotPotBlock checkBlock)) continue;
            if (checkBlock.isMixedPot()) continue;

            if (checkBlock.canMixWithSpicy()) {
                checkConvertToMixed(level, checkPos, checkState);
            } else if (checkBlock.isSpicyPot()) {
                checkSpicyConvertToMixed(level, checkPos, checkState);
            }
        }
    }

    private static void checkConvertToMixed(Level level, BlockPos pos, BlockState state) {
        for (Direction dir : HORIZONTAL_DIRECTIONS) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.getBlock() instanceof AbstractHotPotBlock neighborBlock) {
                if (neighborBlock.isSpicyPot()) {
                    convertToMixedPot(level, pos, state);
                    convertToMixedPot(level, neighborPos, neighborState);
                    return;
                }
            }
        }
    }

    private static void checkSpicyConvertToMixed(Level level, BlockPos pos, BlockState state) {
        for (Direction dir : HORIZONTAL_DIRECTIONS) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.getBlock() instanceof AbstractHotPotBlock neighborBlock) {
                if (neighborBlock.canMixWithSpicy()) {
                    convertToMixedPot(level, pos, state);
                    convertToMixedPot(level, neighborPos, neighborState);
                    return;
                }
            }
        }
    }

    private static void convertToMixedPot(Level level, BlockPos pos, BlockState oldState) {
        if (oldState.getBlock() instanceof MixPlainSpicyHotPotBlock) {
            return;
        }

        Block mixedBlock = ModBlocks.MIXPLAIN_SPICY_HOT_POT.get();

        ItemStack savedStack1 = ItemStack.EMPTY;
        ItemStack savedStack2 = ItemStack.EMPTY;
        float savedProgress1 = 0f;
        float savedProgress2 = 0f;

        if (level.getBlockEntity(pos) instanceof HotPotBlockEntity oldBE) {
            savedStack1 = oldBE.getStack1().copy();
            savedStack2 = oldBE.getStack2().copy();
            savedProgress1 = oldBE.getStack1Progress();
            savedProgress2 = oldBE.getStack2Progress();
            oldBE.setStack1NoSync(ItemStack.EMPTY);
            oldBE.setStack2NoSync(ItemStack.EMPTY);
        }

        BlockState newState = mixedBlock.defaultBlockState()
                .setValue(NORTH, oldState.getValue(NORTH))
                .setValue(SOUTH, oldState.getValue(SOUTH))
                .setValue(EAST, oldState.getValue(EAST))
                .setValue(WEST, oldState.getValue(WEST))
                .setValue(DOWN, oldState.getValue(DOWN))
                .setValue(UP, oldState.getValue(UP));

        level.setBlock(pos, newState, 3);

        if (level.getBlockEntity(pos) instanceof HotPotBlockEntity newBE) {
            newBE.setStack1(savedStack1);
            newBE.setStack2(savedStack2);
            newBE.setStack1ProgressDirectly(savedProgress1);
            newBE.setStack2ProgressDirectly(savedProgress2);
            newBE.markLayerTypeDirty();
        }
    }

    // ========== 邻居通知 ==========
    private void notifyNeighborLayerChange(Level level, BlockPos pos) {
        for (Direction dir : new Direction[]{Direction.UP, Direction.DOWN}) {
            BlockPos neighborPos = pos.relative(dir);
            if (level.getBlockEntity(neighborPos) instanceof HotPotBlockEntity neighborBE) {
                neighborBE.markLayerTypeDirty();
            }
            BlockPos neighbor2Pos = neighborPos.relative(dir);
            if (level.getBlockEntity(neighbor2Pos) instanceof HotPotBlockEntity neighbor2BE) {
                neighbor2BE.markLayerTypeDirty();
            }
        }
    }

    private void triggerSecondOrderUpdate(Level level, BlockPos centerPos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = centerPos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);
            if (neighborState.is(HOT_POT_BLOCKS)) {
                BlockState newState = calculateState(neighborState, level, neighborPos);
                if (newState != neighborState) {
                    level.setBlock(neighborPos, newState, 3);
                }
                for (Direction dir2 : Direction.values()) {
                    BlockPos neighbor2Pos = neighborPos.relative(dir2);
                    if (neighbor2Pos.equals(centerPos)) continue;
                    BlockState neighbor2State = level.getBlockState(neighbor2Pos);
                    if (neighbor2State.is(HOT_POT_BLOCKS)) {
                        BlockState newState2 = calculateState(neighbor2State, level, neighbor2Pos);
                        if (newState2 != neighbor2State) {
                            level.setBlock(neighbor2Pos, newState2, 3);
                        }
                    }
                }
            }
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (level instanceof Level realLevel) {
            if (realLevel.getBlockEntity(pos) instanceof HotPotBlockEntity be) {
                be.markLayerTypeDirty();
            }
        }
        return calculateState(state, level, pos);
    }

    private BlockState calculateState(BlockState state, LevelAccessor level, BlockPos pos) {
        return state
                .setValue(NORTH, !isHotPot(level, pos.north()))
                .setValue(SOUTH, !isHotPot(level, pos.south()))
                .setValue(EAST, !isHotPot(level, pos.east()))
                .setValue(WEST, !isHotPot(level, pos.west()))
                .setValue(DOWN, !isHotPot(level, pos.below()))
                .setValue(UP, !isHotPot(level, pos.above()));
    }

    private boolean isHotPot(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos).is(HOT_POT_BLOCKS);
    }

    // ========== 碰撞箱 ==========
    private int getShapeIndex(BlockState state) {
        int index = 0;
        if (state.getValue(NORTH)) index |= 1;
        if (state.getValue(SOUTH)) index |= 2;
        if (state.getValue(EAST)) index |= 4;
        if (state.getValue(WEST)) index |= 8;
        if (state.getValue(DOWN)) index |= 16;
        return index;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int index = getShapeIndex(state);
        VoxelShape shape = VISUAL_SHAPE_CACHE[index];
        // 当完全被包围时，给一个微小的形状使方块仍可被选中和破坏
        if (shape.isEmpty()) {
            return Block.box(1, 1, 1, 15, 15, 15);
        }
        return shape;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int index = getShapeIndex(state);
        boolean isTopLayer = state.getValue(UP);

        if (isTopLayer && context instanceof EntityCollisionContext entityCtx) {
            Entity entity = entityCtx.getEntity();
            if (entity != null) {
                double relY = entity.getY() - pos.getY();
                if (relY > 0.5) {
                    return COLLISION_SHAPE_CACHE[index][1];
                }
            }
        }

        return COLLISION_SHAPE_CACHE[index][isTopLayer ? 1 : 0];
        // 当 index=0 时返回 Shapes.empty()，实体可以自由通过内部
    }

    // ========== 浮力系统 ==========
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        Vec3 motion = entity.getDeltaMovement();
        boolean isTopLayer = state.getValue(UP);

        entity.setDeltaMovement(
                motion.x * 0.8,
                motion.y * 0.8,
                motion.z * 0.8
        );

        if (entity instanceof Player player) {
            handlePlayerFluid(player, level, pos, isTopLayer);
        } else if (entity instanceof LivingEntity living) {
            double buoyancy = 0.04;
            if (isTopLayer) {
                double relY = entity.getY() - pos.getY();
                if (relY > 0.7) {
                    buoyancy = 0.02;
                }
            }
            entity.setDeltaMovement(entity.getDeltaMovement().add(0, buoyancy, 0));

            if (!(living instanceof Player p && p.isCreative())) {
                int air = living.getAirSupply();
                living.setAirSupply(decreaseAirSupply(living, air));
                if (living.getAirSupply() <= -20) {
                    living.setAirSupply(0);
                    living.hurt(level.damageSources().drown(), 2.0F);
                }
            }
        } else if (entity instanceof ItemEntity) {
            entity.setDeltaMovement(
                    entity.getDeltaMovement().x * 0.6,
                    entity.getDeltaMovement().y + 0.04,
                    entity.getDeltaMovement().z * 0.6
            );
        }

        entity.fallDistance = 0;
    }

    private void handlePlayerFluid(Player player, Level level, BlockPos pos, boolean isTopLayer) {
        Vec3 motion = player.getDeltaMovement();
        double hSpeed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        double relY = player.getY() - pos.getY();

        boolean isJumping = false;
        boolean isMovingForward = hSpeed > 0.01;

        if (level.isClientSide) {
            isJumping = isClientJumping(player);
        }

        double surfaceTargetY = pos.getY() + 1.2;

        // ===== 判断玩家是否被四面围住 =====
        // 向上查找柱子的顶层方块，在顶层检查四面围栏
        boolean isEnclosed = false;
        {
            BlockPos topPos = pos;
            // 向上找到顶层
            while (true) {
                BlockPos abovePos = topPos.above();
                BlockState aboveState = level.getBlockState(abovePos);
                if (aboveState.is(HOT_POT_BLOCKS)) {
                    topPos = abovePos;
                } else {
                    break;
                }
            }
            BlockState topState = level.getBlockState(topPos);
            if (topState.getBlock() instanceof AbstractHotPotBlock) {
                boolean northWall = topState.getValue(NORTH);
                boolean southWall = topState.getValue(SOUTH);
                boolean eastWall = topState.getValue(EAST);
                boolean westWall = topState.getValue(WEST);
                isEnclosed = northWall && southWall && eastWall && westWall;
            }
        }

        if (player.isCrouching()) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, -0.06, 0));
        } else if (isTopLayer && relY > 0.4) {
            // ===== 顶端水面区域 =====
            if (isJumping && isMovingForward) {
                double currentY = player.getY();
                double diff = surfaceTargetY - currentY;
                double surfaceForce = diff > 0 ? diff * 0.2 : diff * 0.15;
                player.setDeltaMovement(player.getDeltaMovement().add(0, surfaceForce, 0));
                Vec3 look = player.getLookAngle();
                double horizBoost = 0.04;
                player.setDeltaMovement(player.getDeltaMovement().add(
                        look.x * horizBoost, 0.03, look.z * horizBoost
                ));

                // 被围住时给予额外弹射力，帮助跳出
                if (isEnclosed && relY > 0.5) {
                    player.setDeltaMovement(player.getDeltaMovement().add(
                            look.x * 0.08, 0.15, look.z * 0.08
                    ));
                }

            } else if (isJumping) {
                double currentY = player.getY();
                double diff = surfaceTargetY - currentY;
                double surfaceForce = diff > 0 ? diff * 0.2 : diff * 0.04;
                player.setDeltaMovement(player.getDeltaMovement().add(0, surfaceForce, 0));

                // 被围住时给予额外向上弹射力
                if (isEnclosed && relY > 0.5) {
                    player.setDeltaMovement(player.getDeltaMovement().add(0, 0.18, 0));
                }

            } else if (isMovingForward) {
                Vec3 look = player.getLookAngle();
                double horizBoost = 0.03;
                player.setDeltaMovement(player.getDeltaMovement().add(
                        look.x * horizBoost, 0.02, look.z * horizBoost
                ));
            } else {
                double currentY = player.getY();
                double diff = (surfaceTargetY - 0.3) - currentY;
                if (Math.abs(diff) < 0.15) {
                    player.setDeltaMovement(player.getDeltaMovement().add(0, diff * 0.05, 0));
                } else {
                    player.setDeltaMovement(player.getDeltaMovement().add(0, diff * 0.08, 0));
                }
            }
        } else {
            // ===== 水面以下 =====
            if (isJumping) {
                // 在水面以下时，如果被围住，也给予额外上升力
                double jumpForce = isEnclosed ? 0.08 : 0.05;
                player.setDeltaMovement(player.getDeltaMovement().add(0, jumpForce, 0));
            } else if (isMovingForward) {
                double upForce = Math.min(hSpeed * 0.8, 0.04);
                player.setDeltaMovement(player.getDeltaMovement().add(0, upForce, 0));
            } else {
                player.setDeltaMovement(player.getDeltaMovement().add(0, 0.02, 0));
            }
        }

        // 冲刺游泳
        if (player.isSprinting() && hSpeed > 0.05) {
            player.setSwimming(true);
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(player.getDeltaMovement().add(
                    look.x * 0.02, look.y * 0.02, look.z * 0.02
            ));
        }

        // 溺水
        if (!player.isCreative()) {
            int air = player.getAirSupply();
            player.setAirSupply(decreaseAirSupply(player, air));
            if (player.getAirSupply() <= -20) {
                player.setAirSupply(0);
                player.hurt(player.level().damageSources().drown(), 2.0F);
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    private boolean isClientJumping(Player player) {
        if (player instanceof net.minecraft.client.player.LocalPlayer localPlayer) {
            return localPlayer.input != null && localPlayer.input.jumping;
        }
        return false;
    }

    private int decreaseAirSupply(LivingEntity entity, int currentAir) {
        int respiration = net.minecraft.world.item.enchantment.EnchantmentHelper.getRespiration(entity);
        if (respiration > 0 && entity.getRandom().nextInt(respiration + 1) > 0) {
            return currentAir;
        }
        return currentAir - 1;
    }

    // ========== 烟雾粒子效果 ==========
    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);

        boolean isTop = state.getValue(UP);
        if (!isTop) return;

        if (!(level.getBlockEntity(pos) instanceof HotPotBlockEntity hotPotBE)) return;
        if (!hotPotBE.hasHeatSource()) return;

        if (random.nextInt(2) == 0) {
            double x = pos.getX() + 0.15 + random.nextDouble() * 0.7;
            double y = pos.getY() + 1.0;
            double z = pos.getZ() + 0.15 + random.nextDouble() * 0.7;
            level.addParticle(
                    ModParticles.HOT_POT_STEAM.get(),
                    x, y, z,
                    (random.nextDouble() - 0.5) * 0.01,
                    0.025 + random.nextDouble() * 0.025,
                    (random.nextDouble() - 0.5) * 0.01
            );
        }

        if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double y = pos.getY() + 1.0;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            level.addParticle(
                    ModParticles.HOT_POT_STEAM.get(),
                    x, y, z,
                    (random.nextDouble() - 0.5) * 0.008,
                    0.04 + random.nextDouble() * 0.02,
                    (random.nextDouble() - 0.5) * 0.008
            );
        }

        if (random.nextInt(8) == 0) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 1.0;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            level.addParticle(
                    ModParticles.HOT_POT_STEAM.get(),
                    x, y, z,
                    0, 0.06, 0
            );
        }
    }

    // ========== 右键交互 ==========
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack heldItem = player.getItemInHand(hand);

        if (!player.isShiftKeyDown() && heldItem.getItem() instanceof net.minecraft.world.item.BlockItem blockItem) {
            if (blockItem.getBlock().defaultBlockState().is(HOT_POT_BLOCKS)) {
                return InteractionResult.PASS;
            }
        }

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HotPotBlockEntity hotPot) {
            Direction hitFace = hit.getDirection();
            boolean useStack1 = (hitFace == Direction.NORTH || hitFace == Direction.WEST || hitFace == Direction.UP);

            if (!heldItem.isEmpty()) {
                ItemStack targetStack = useStack1 ? hotPot.getStack1() : hotPot.getStack2();
                if (targetStack.isEmpty()) {
                    ItemStack toStore = heldItem.copy();
                    toStore.setCount(1);
                    if (useStack1) {
                        hotPot.setStack1(toStore);
                    } else {
                        hotPot.setStack2(toStore);
                    }
                    if (!player.isCreative()) {
                        heldItem.shrink(1);
                    }
                    return InteractionResult.SUCCESS;
                }
            } else {
                if (useStack1 && !hotPot.getStack1().isEmpty()) {
                    player.setItemInHand(hand, hotPot.getStack1().copy());
                    hotPot.setStack1(ItemStack.EMPTY);
                    return InteractionResult.SUCCESS;
                } else if (!useStack1 && !hotPot.getStack2().isEmpty()) {
                    player.setItemInHand(hand, hotPot.getStack2().copy());
                    hotPot.setStack2(ItemStack.EMPTY);
                    return InteractionResult.SUCCESS;
                }

                if (!hotPot.getStack1().isEmpty()) {
                    player.setItemInHand(hand, hotPot.getStack1().copy());
                    hotPot.setStack1(ItemStack.EMPTY);
                    return InteractionResult.SUCCESS;
                } else if (!hotPot.getStack2().isEmpty()) {
                    player.setItemInHand(hand, hotPot.getStack2().copy());
                    hotPot.setStack2(ItemStack.EMPTY);
                    return InteractionResult.SUCCESS;
                }
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ========== 方块实体 ==========
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HotPotBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.HOT_POT.get()) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof HotPotBlockEntity hotPot) {
                hotPot.tick(lvl, pos, st);
            }
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public abstract String getTopTexturePath();

    public String getUnderwaterOverlayTexture() {
        return getTopTexturePath();
    }

    public int getSurfaceColor() {
        return 0xFFCCBBAA;
    }
}
