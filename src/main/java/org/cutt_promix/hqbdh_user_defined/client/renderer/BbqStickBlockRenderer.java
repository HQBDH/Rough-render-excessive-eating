package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.block.BbqPose;
import org.cutt_promix.hqbdh_user_defined.block.BbqStickBlock;
import org.cutt_promix.hqbdh_user_defined.blockentity.BbqStickBlockEntity;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.List;

public class BbqStickBlockRenderer implements BlockEntityRenderer<BbqStickBlockEntity> {

    private final ItemRenderer itemRenderer;
    private BakedModel cachedStickModel = null;
    private boolean modelCached = false;

    // --- 竖直参数 ---
    private static final float VERTICAL_STICK_SCALE_XZ = 0.5f;
    private static final float VERTICAL_STICK_SCALE_Y = 2f;
    private static final float VERTICAL_STICK_Y = 1.1f;
    private static final float VERTICAL_STICK_X = 0.0f;
    private static final float VERTICAL_STICK_Z = 0.0f;

    private static final float VERTICAL_ITEM_START_Y = 0.4f;
    private static final float VERTICAL_ITEM_SPACING = 0.33f;
    private static final float VERTICAL_ITEM_SCALE = 0.42f;
    private static final float VERTICAL_ITEM_X = 0.0f;
    private static final float VERTICAL_ITEM_Z = 0.0f;

    // --- 倾斜参数 ---
    private static final float TILTED_STICK_SCALE_XZ = 0.7f;
    private static final float TILTED_STICK_SCALE_Y = 2.2f;
    private static final float TILTED_ANGLE = 55f;
    private static final float TILTED_STICK_Y = 1.7f;
    private static final float TILTED_STICK_Z = -1.3f;
    private static final float TILTED_STICK_X = 0.0f;

    private static final float TILTED_ITEM_START = 0.4f;
    private static final float TILTED_ITEM_SPACING = 0.33f;
    private static final float TILTED_ITEM_SCALE = 0.42f;
    private static final float TILTED_ITEM_Y = 1.32f;
    private static final float TILTED_ITEM_X = 0.0f;
    private static final float TILTED_ITEM_Z = 0.005f;

    /**
     * Z-fighting 防护偏移量（单位：方块坐标）。
     * 0.003 约等于 0.05 像素，肉眼不可见但足以区分深度。
     */
    private static final float Z_FIGHT_OFFSET = 0.003f;

    /**
     * 确定性偏移序列：保证相邻槽位偏移方向不同。
     * 0 = 不动, 1 = 偏远(+), -1 = 偏近(-)
     */
    private static final float[] Z_FIGHT_PATTERN = {0f, 1f, -1f, 1f, 0f, -1f};

    /**
     * 根据槽位索引获取深度偏移量。
     * 偏移施加在签子的纵轴方向（竖直时为 Y 轴，倾斜时沿签子方向）。
     */
    private static float getZFightOffset(int slotIndex) {
        int patternIndex = slotIndex % Z_FIGHT_PATTERN.length;
        return Z_FIGHT_PATTERN[patternIndex] * Z_FIGHT_OFFSET;
    }

    public BbqStickBlockRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(BbqStickBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        if (level == null) return;

        BlockPos pos = blockEntity.getBlockPos();
        int light = getLightLevel(level, pos);

        BbqPose pose = blockEntity.getBlockState().getValue(BbqStickBlock.POSE);
        Direction facing = blockEntity.getBlockState().getValue(BbqStickBlock.FACING);

        ItemStack bbqStick = blockEntity.getCachedItemStack();

        poseStack.pushPose();
        {
            poseStack.translate(0.5, 0.0, 0.5);

            if (pose == BbqPose.VERTICAL) {
                renderVertical(blockEntity, bbqStick, poseStack, bufferSource, light, level, facing);
            } else {
                renderTilted(blockEntity, bbqStick, poseStack, bufferSource, light, level, facing);
            }
        }
        poseStack.popPose();
    }

    // ==================== 竖直 ====================

    private void renderVertical(BbqStickBlockEntity blockEntity, ItemStack bbqStick,
                                PoseStack poseStack, MultiBufferSource bufferSource,
                                int light, Level level, Direction facing) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel stickModel = getStickModel();
        float rotation = getRotationForDirection(facing);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        // ===== 签子 =====
        poseStack.pushPose();
        {
            poseStack.translate(VERTICAL_STICK_X, VERTICAL_STICK_Y, VERTICAL_STICK_Z);
            poseStack.scale(VERTICAL_STICK_SCALE_XZ, VERTICAL_STICK_SCALE_Y, VERTICAL_STICK_SCALE_XZ);

            if (stickModel != null && stickModel != mc.getModelManager().getMissingModel()) {
                BbqRenderHelper.renderWithSeasonings(
                        itemRenderer,
                        new ItemStack(ModItems.BBQ_STICK.get()),
                        bbqStick,
                        stickModel,
                        poseStack, bufferSource, light,
                        OverlayTexture.NO_OVERLAY
                );
            }
        }
        poseStack.popPose();

        // ===== 食材 =====
        renderItemsOnStick(blockEntity.getSlotItems(), bbqStick, poseStack, bufferSource,
                light, level,
                VERTICAL_ITEM_X, VERTICAL_ITEM_START_Y, VERTICAL_ITEM_Z,
                VERTICAL_ITEM_SPACING, VERTICAL_ITEM_SCALE);
    }

    // ==================== 倾斜 ====================

    private void renderTilted(BbqStickBlockEntity blockEntity, ItemStack bbqStick,
                              PoseStack poseStack, MultiBufferSource bufferSource,
                              int light, Level level, Direction facing) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel stickModel = getStickModel();
        float rotation = getRotationForDirection(facing);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        poseStack.translate(TILTED_STICK_X, 0, TILTED_STICK_Z);
        poseStack.mulPose(Axis.XP.rotationDegrees(TILTED_ANGLE));

        // ===== 签子 =====
        poseStack.pushPose();
        {
            poseStack.translate(0, TILTED_STICK_Y, 0);
            poseStack.scale(TILTED_STICK_SCALE_XZ, TILTED_STICK_SCALE_Y, TILTED_STICK_SCALE_XZ);

            if (stickModel != null && stickModel != mc.getModelManager().getMissingModel()) {
                BbqRenderHelper.renderWithSeasonings(
                        itemRenderer,
                        new ItemStack(ModItems.BBQ_STICK.get()),
                        bbqStick,
                        stickModel,
                        poseStack, bufferSource, light,
                        OverlayTexture.NO_OVERLAY
                );
            }
        }
        poseStack.popPose();

        // ===== 食材 =====
        renderItemsOnStick(blockEntity.getSlotItems(), bbqStick, poseStack, bufferSource,
                light, level,
                TILTED_ITEM_X, TILTED_ITEM_START + TILTED_ITEM_Y, TILTED_ITEM_Z,
                TILTED_ITEM_SPACING, TILTED_ITEM_SCALE);
    }

    // ==================== 通用食材渲染 ====================

    private void renderItemsOnStick(List<ItemStack> slotItems, ItemStack bbqStick,
                                    PoseStack poseStack, MultiBufferSource bufferSource,
                                    int light, Level level,
                                    float baseX, float baseY, float baseZ,
                                    float spacing, float scale) {
        for (int i = 0; i < slotItems.size(); i++) {
            ItemStack slotItem = slotItems.get(i);
            if (slotItem.isEmpty()) continue;

            poseStack.pushPose();
            {
                float y = baseY + i * spacing;

                // 【Z-fighting 修复】根据槽位索引施加微小的深度偏移
                // 偏移方向沿 Y 轴（签子纵轴方向），相邻槽位偏移不同
                float zFightOff = getZFightOffset(i);
                poseStack.translate(baseX, y + zFightOff, baseZ);

                poseStack.scale(scale, scale, scale);

                BakedModel itemModel = itemRenderer.getModel(slotItem, level, null, 0);
                boolean isBlockModel = itemModel.isGui3d();

                if (isBlockModel) {
                    poseStack.scale(0.7f, 0.7f, 0.7f);
                    if (i % 2 == 1) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(180));
                    }
                } else {
                    if (i % 2 == 0) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(180));
                    }
                }

                BbqRenderHelper.renderWithSeasonings(
                        itemRenderer,
                        slotItem, bbqStick,
                        itemModel,
                        poseStack, bufferSource, light,
                        OverlayTexture.NO_OVERLAY
                );
            }
            poseStack.popPose();
        }
    }

    // ==================== 工具 ====================

    private BakedModel getStickModel() {
        if (!modelCached) {
            modelCached = true;
            Minecraft mc = Minecraft.getInstance();
            ResourceLocation modelLocation = new ResourceLocation(
                    Hqbdh_user_defined.MODID, "item/bbq_stick_base");
            cachedStickModel = mc.getModelManager().getModel(modelLocation);
            if (cachedStickModel == null || cachedStickModel == mc.getModelManager().getMissingModel()) {
                ResourceLocation blockModelLocation = new ResourceLocation(
                        Hqbdh_user_defined.MODID, "block/bbq_stick");
                cachedStickModel = mc.getModelManager().getModel(blockModelLocation);
            }
        }
        return cachedStickModel;
    }

    private float getRotationForDirection(Direction direction) {
        return switch (direction) {
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> -90;
            default -> 0;
        };
    }

    private int getLightLevel(Level level, BlockPos pos) {
        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(LightLayer.SKY, pos);
        return LightTexture.pack(blockLight, skyLight);
    }
}