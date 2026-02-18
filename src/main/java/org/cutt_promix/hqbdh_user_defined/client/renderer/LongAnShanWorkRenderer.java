package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.block.LongAnShanWorkBlock;
import org.cutt_promix.hqbdh_user_defined.blockentity.LongAnShanWorkBlockEntity;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.List;

/**
 * 案山工作台渲染器
 *
 * 渲染逻辑：
 * 1. 使用 renderModelLists 直接渲染签子模型（避免触发 BEWLR）
 * 2. 手动渲染槽位物品
 * 3. 根据方块朝向调整渲染方向
 *
 * 坐标系说明（站在方块南侧向北看）：
 * - X轴：东(+) ← → 西(-)
 * - Y轴：上(+) ↑ ↓ 下(-)
 * - Z轴：南(+) ← → 北(-)
 */
public class LongAnShanWorkRenderer implements BlockEntityRenderer<LongAnShanWorkBlockEntity> {

    private final ItemRenderer itemRenderer;

    // 签子模型缓存
    private BakedModel cachedStickModel = null;
    private boolean modelCached = false;

    // =====================================================================
    // 【可调整参数区域】- 修改这里来调整渲染效果
    // =====================================================================

    // --- 签子整体参数 ---
    /** 签子在Y轴上的高度（相对于方块底部，1.0=方块顶部） */
    private static final float STICK_HEIGHT = 0.65f;

    /** 签子缩放比例（1.0=原始大小） */
    private static final float STICK_SCALE = 0.5f;

    /** 签子X轴旋转（让签子平躺，90=完全平躺） */
    private static final float STICK_ROTATION_X = 90f;

    /** 签子Y轴旋转（调整签子朝向，影响签子头尾方向） */
    private static final float STICK_ROTATION_Y = 90f;
    private static final float STICK_OFFSET_Z = 0.02f;  // ← 负值让签子向北移动
    // --- 物品排列参数 ---
    /**
     * 第一个物品(槽位0)的偏移位置
     * 正值=向签子前端(柄的反方向)，负值=向签子后端(柄的方向)
     */
    private static final float ITEM_START_OFFSET = 0.36f;

    /**
     * 物品之间的间距
     * 槽位i的位置 = ITEM_START_OFFSET - i * ITEM_SPACING
     */
    private static final float ITEM_SPACING = 0.18f;

    /** 物品在Y轴上的高度偏移（让物品浮在签子上方） */
    private static final float ITEM_HEIGHT_OFFSET = 0.38f;

    /** 物品的基础缩放比例 */
    private static final float ITEM_SCALE = 0.35f;

    /** 3D方块物品的额外缩放（相对于基础缩放） */
    private static final float BLOCK_ITEM_EXTRA_SCALE = 0.7f;

    /** 2D物品的旋转角度增量（每个槽位增加的角度，用于自然感） */
    private static final float FLAT_ITEM_ROTATION_STEP = 15f;

    /** 2D物品的旋转角度基础偏移 */
    private static final float FLAT_ITEM_ROTATION_BASE = -30f;

    // =====================================================================

    public LongAnShanWorkRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(LongAnShanWorkBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {

        Level level = blockEntity.getLevel();
        if (level == null) return;

        List<ItemStack> items = blockEntity.getAllItems();

        // 检查是否有任何物品需要渲染
        boolean hasItems = false;
        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                hasItems = true;
                break;
            }
        }
        if (!hasItems) return;

        // 获取方块朝向
        Direction facing = blockEntity.getBlockState().getValue(LongAnShanWorkBlock.FACING);

        // 获取方块位置和光照
        BlockPos pos = blockEntity.getBlockPos();
        int light = getLightLevel(level, pos.above());

        // ==================== 开始渲染 ====================
        poseStack.pushPose();
        {
            // 步骤1: 移动到方块中心上方
            poseStack.translate(0.5, STICK_HEIGHT, 0.5+STICK_OFFSET_Z);

            // 步骤2: 根据方块朝向旋转（让签子与玩家面对方向对齐）
            float facingRotation = getFacingRotation(facing);
            poseStack.mulPose(Axis.YP.rotationDegrees(facingRotation));

            // 步骤3: 渲染签子模型
            renderStickModel(poseStack, buffer, light);

            // 步骤4: 渲染签子上的物品
            renderItemsOnStick(items, poseStack, buffer, light, level, pos);
        }
        poseStack.popPose();
    }

    // ==================== 签子模型渲染 ====================

    /**
     * 获取签子模型（带缓存）
     */
    private BakedModel getStickModel() {
        if (!modelCached) {
            modelCached = true;
            Minecraft mc = Minecraft.getInstance();

            // 优先尝试获取 item/bbq_stick_base 模型
            ResourceLocation baseModelLocation = new ResourceLocation(
                    Hqbdh_user_defined.MODID, "item/bbq_stick_base");
            cachedStickModel = mc.getModelManager().getModel(baseModelLocation);

            // 如果失败，尝试获取 block/bbq_stick 模型
            if (cachedStickModel == null || cachedStickModel == mc.getModelManager().getMissingModel()) {
                ResourceLocation blockModelLocation = new ResourceLocation(
                        Hqbdh_user_defined.MODID, "block/bbq_stick");
                cachedStickModel = mc.getModelManager().getModel(blockModelLocation);
            }

            // 调试输出
            if (cachedStickModel == null || cachedStickModel == mc.getModelManager().getMissingModel()) {
                System.err.println("[LongAnShanWorkRenderer] 警告: 无法加载签子模型!");
            }
        }
        return cachedStickModel;
    }

    /**
     * 渲染签子模型
     */
    private void renderStickModel(PoseStack poseStack, MultiBufferSource buffer, int light) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel stickModel = getStickModel();

        if (stickModel == null || stickModel == mc.getModelManager().getMissingModel()) {
            return; // 模型不可用，跳过渲染
        }

        poseStack.pushPose();
        {
            // 签子平躺（X轴旋转）
            poseStack.mulPose(Axis.XP.rotationDegrees(STICK_ROTATION_X));

            // Y轴旋转（调整签子朝向）
            poseStack.mulPose(Axis.YP.rotationDegrees(STICK_ROTATION_Y));

            // 缩放签子
            poseStack.scale(STICK_SCALE, STICK_SCALE, STICK_SCALE);

            // 创建干净的ItemStack用于渲染（避免NBT数据影响）
            ItemStack renderStack = new ItemStack(ModItems.BBQ_STICK.get());

            // 【关键】使用 renderModelLists 直接渲染模型，避免触发 BEWLR
            itemRenderer.renderModelLists(
                    stickModel,
                    renderStack,
                    light,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    buffer.getBuffer(RenderType.cutout())
            );
        }
        poseStack.popPose();
    }

    // ==================== 物品渲染 ====================

    /**
     * 渲染签子上的物品
     */
    private void renderItemsOnStick(List<ItemStack> items, PoseStack poseStack,
                                    MultiBufferSource buffer, int light, Level level, BlockPos pos) {

        for (int slotIndex = 0; slotIndex < items.size(); slotIndex++) {
            ItemStack item = items.get(slotIndex);
            if (item.isEmpty()) continue;

            poseStack.pushPose();
            {
                // 计算物品在签子上的位置
                // 签子经过旋转后是沿某个水平方向的，物品沿着这个方向排列
                float offsetAlongStick = ITEM_START_OFFSET - slotIndex * ITEM_SPACING;

                // 平移到物品位置
                // 注意：签子经过 X轴90° + Y轴90° 旋转后，原本的Z轴变成了水平方向
                // 所以我们沿Z轴偏移来让物品沿签子排列
                poseStack.translate(0, ITEM_HEIGHT_OFFSET, offsetAlongStick);

                // 物品平铺（X轴旋转90°让物品正面朝上）
                poseStack.mulPose(Axis.XP.rotationDegrees(90));

                // 判断物品是否为3D模型（方块）
                BakedModel model = itemRenderer.getModel(item, level, null, 0);
                boolean isBlockModel = model.isGui3d();

                // 应用基础缩放
                poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);

                if (isBlockModel) {
                    // === 3D方块物品处理 ===
                    poseStack.scale(BLOCK_ITEM_EXTRA_SCALE, BLOCK_ITEM_EXTRA_SCALE, BLOCK_ITEM_EXTRA_SCALE);

                    // 奇数槽位(1,3)旋转180°，让相邻方块交错显示
                    if (slotIndex % 2 == 1) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(180));
                    }
                } else {
                    // === 2D扁平物品处理 ===
                    // 轻微旋转增加自然感
                    float zRotation = slotIndex * FLAT_ITEM_ROTATION_STEP + FLAT_ITEM_ROTATION_BASE;
                    poseStack.mulPose(Axis.ZP.rotationDegrees(zRotation));

                    // 奇数槽位额外旋转180°
                    if (slotIndex % 2 == 1) {
                        poseStack.mulPose(Axis.ZP.rotationDegrees(180));
                    }
                }

                // 渲染物品
                itemRenderer.renderStatic(
                        item,
                        ItemDisplayContext.FIXED,
                        light,
                        OverlayTexture.NO_OVERLAY,
                        poseStack,
                        buffer,
                        level,
                        (int) pos.asLong()
                );
            }
            poseStack.popPose();
        }
    }

    // ==================== 工具方法 ====================

    /**
     * 根据方块朝向获取Y轴旋转角度
     *
     * 方块FACING表示玩家放置时面对的方向（方块正面朝向玩家）
     * 我们需要让签子与玩家视线垂直（横向放置）
     *
     * 【调整说明】如果签子方向不对，修改这里的返回值：
     * - 增加90°：签子顺时针旋转90°
     * - 减少90°：签子逆时针旋转90°
     * - 增加180°：签子头尾调换
     */
    private float getFacingRotation(Direction facing) {
        return switch (facing) {
            case NORTH -> 180f;   // 原90 + 90
            case SOUTH -> 0f;     // 原270 + 90 = 360 = 0
            case WEST -> 270f;    // 原180 + 90
            case EAST -> 90f;     // 原0 + 90
            default -> 180f;
        };
        /*     return switch (facing) {
            case NORTH -> 90f;   // 玩家面向北放置，签子东西向
            case SOUTH -> 270f;  // 玩家面向南放置，签子东西向（反向）
            case WEST -> 180f;   // 玩家面向西放置，签子南北向
            case EAST -> 0f;     // 玩家面向东放置，签子南北向（反向）
            default -> 90f;
        };
        * */
    }

    /**
     * 获取光照等级
     */
    private int getLightLevel(Level level, BlockPos pos) {
        if (level == null) return LightTexture.FULL_BRIGHT;

        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(LightLayer.SKY, pos);
        return LightTexture.pack(blockLight, skyLight);
    }
}
