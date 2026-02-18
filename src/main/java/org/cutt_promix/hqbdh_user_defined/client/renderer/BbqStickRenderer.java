package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;

import java.util.List;

public class BbqStickRenderer extends BlockEntityWithoutLevelRenderer {

    private final Minecraft minecraft;
    private final ItemRenderer itemRenderer;

    private BakedModel cachedStickModel = null;
    private boolean modelCached = false;

    // ==============================================================
    //  ★ 手持 / 第三人称等默认场景参数（已还原）
    // ==============================================================
    // --- 签子本体 ---
    private static final float STICK_OFFSET_X = -0.05f;   // 左负右正
    private static final float STICK_OFFSET_Y = 0.11f;    // 上下
    private static final float STICK_OFFSET_Z = 0.03f;    // 远近（正=近）
    private static final float STICK_SCALE_XZ = 0.6f;     // ✅ 还原：0.7 → 1.0
    private static final float STICK_SCALE_Y = 1.9f;      // ✅ 还原：1.2 → 0.8

    // --- 签上物品 ---
    private static final float ITEM_START_Y = 1.21f;      // ✅ 还原：1.35 → 1.21
    private static final float ITEM_OFFSET_X = 0.0f;
    private static final float ITEM_SPACING = 0.30f;      // ✅ 还原：0.36 → 0.30
    private static final float ITEM_OFFSET_Z = 0.018f;
    private static final float ITEM_SCALE = 0.4f;         // ✅ 还原：0.32 → 0.4
    private static final float BLOCK_ITEM_SCALE_FACTOR = 0.6f;

    // ==============================================================
    //  ★ GUI 场景参数（已还原）
    // ==============================================================
    private static final float GUI_STICK_OFFSET_X = 0.0f;
    private static final float GUI_STICK_OFFSET_Y = -0.2f;
    private static final float GUI_STICK_OFFSET_Z = 0.12f;//-0.02f
    private static final float GUI_STICK_SCALE_XZ = 1.0f;   // ✅ 还原：0.7 → 1.0
    private static final float GUI_STICK_SCALE_Y = 1.0f;    // ✅ 还原：0.7 → 0.5

    private static final float GUI_ITEM_START_Y = 0.88f;    // ✅ 还原：1.0 → 0.88
    private static final float GUI_ITEM_OFFSET_X = 0.0f;
    private static final float GUI_ITEM_SPACING = 0.22f;    // ✅ 还原：0.28 → 0.22
    private static final float GUI_ITEM_OFFSET_Z = 0.521f;
    private static final float GUI_ITEM_SCALE = 0.38f;      // ✅ 还原：0.30 → 0.38

    // ==============================================================
    //  ★ 掉落物场景参数（已还原）
    // ==============================================================
    private static final float GROUND_STICK_OFFSET_X = 0.0f;
    private static final float GROUND_STICK_OFFSET_Y = -0.2f;
    private static final float GROUND_STICK_OFFSET_Z = -0.64f;
    private static final float GROUND_STICK_SCALE_XZ = 0.6f;  // ✅ 还原：0.7 → 1.0
    private static final float GROUND_STICK_SCALE_Y = 1.1f;   // ✅ 还原：0.7 → 0.5

    private static final float GROUND_ITEM_START_Y = 0.98f;   // ✅ 还原：1.1 → 0.98
    private static final float GROUND_ITEM_OFFSET_X = 0.0f;
    private static final float GROUND_ITEM_SPACING = 0.22f;   // ✅ 还原：0.28 → 0.22
    private static final float GROUND_ITEM_OFFSET_Z = 0.008f;
    private static final float GROUND_ITEM_SCALE = 0.38f;     // ✅ 还原：0.30 → 0.38

    // ==============================================================
    //  ★ 展示框场景参数（已还原）
    // ==============================================================
    private static final float FIXED_STICK_OFFSET_X = 0.0f;
    private static final float FIXED_STICK_OFFSET_Y = -0.4f;
    private static final float FIXED_STICK_OFFSET_Z = 0.22f;
    private static final float FIXED_STICK_SCALE_XZ = 1.0f;   // ✅ 还原：0.7 → 1.0
    private static final float FIXED_STICK_SCALE_Y = 0.5f;    // ✅ 还原：0.7 → 0.5

    private static final float FIXED_ITEM_START_Y = 0.88f;    // ✅ 还原：1.0 → 0.88
    private static final float FIXED_ITEM_OFFSET_X = 0.0f;
    private static final float FIXED_ITEM_SPACING = 0.22f;    // ✅ 还原：0.28 → 0.22
    private static final float FIXED_ITEM_OFFSET_Z = 0.521f;
    private static final float FIXED_ITEM_SCALE = 0.38f;      // ✅ 还原：0.30 → 0.38

    // ==============================================================
    //  Z-fighting 防护
    // ==============================================================
    private static final float Z_FIGHT_OFFSET = 0.003f;
    private static final float[] Z_FIGHT_PATTERN = {0f, 1f, -1f, 1f, 0f, -1f};

    private static float getZFightOffset(int slotIndex) {
        int patternIndex = slotIndex % Z_FIGHT_PATTERN.length;
        return Z_FIGHT_PATTERN[patternIndex] * Z_FIGHT_OFFSET;
    }

    // ==============================================================
    //  构造器
    // ==============================================================
    public BbqStickRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
        this.minecraft = Minecraft.getInstance();
        this.itemRenderer = minecraft.getItemRenderer();
    }

    // ==============================================================
    //  主渲染入口
    // ==============================================================
    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext,
                             PoseStack poseStack, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        BakedModel stickModel = getStickModel();
        if (stickModel == null || stickModel == minecraft.getModelManager().getMissingModel()) {
            return;
        }

        DisplayParams params = getParamsForContext(displayContext);

        poseStack.pushPose();
        {
            poseStack.translate(0.5, 0.5, 0.5);

            if (displayContext == ItemDisplayContext.GUI) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(-45));
            }

            stickModel = stickModel.applyTransform(displayContext, poseStack, false);
            poseStack.translate(params.stickOffsetX, params.stickOffsetY, params.stickOffsetZ);

            renderStickModel(stack, stickModel, poseStack, buffer, packedLight, packedOverlay, params);
            renderItemsOnStick(stack, poseStack, buffer, packedLight, params);
        }
        poseStack.popPose();
    }

    // ==============================================================
    //  签子模型渲染
    // ==============================================================
    private void renderStickModel(ItemStack bbqStick, BakedModel model, PoseStack poseStack,
                                  MultiBufferSource buffer, int packedLight, int packedOverlay,
                                  DisplayParams params) {
        poseStack.pushPose();
        {
            // ★ 核心：XZ用scaleXZ，Y用scaleXZ * scaleY
            // 这样 scaleY > 1 表示比XZ更长，scaleXZ < 1 表示横截面更小
            poseStack.scale(params.stickScaleXZ, params.stickScaleXZ * params.stickScaleY, params.stickScaleXZ);

            BbqRenderHelper.renderWithSeasonings(
                    itemRenderer,
                    bbqStick, bbqStick,
                    model,
                    poseStack, buffer, packedLight, packedOverlay
            );
        }
        poseStack.popPose();
    }

    // ==============================================================
    //  签上物品渲染
    // ==============================================================
    private void renderItemsOnStick(ItemStack bbqStick,
                                    PoseStack poseStack,
                                    MultiBufferSource buffer, int packedLight,
                                    DisplayParams params) {
        List<ItemStack> slotItems = BbqStickItem.getSlotItems(bbqStick);

        boolean hasItems = false;
        for (ItemStack item : slotItems) {
            if (!item.isEmpty()) {
                hasItems = true;
                break;
            }
        }
        if (!hasItems) return;

        for (int slotIndex = 0; slotIndex < slotItems.size(); slotIndex++) {
            ItemStack slotItem = slotItems.get(slotIndex);
            if (slotItem.isEmpty()) continue;

            poseStack.pushPose();
            {
                float yPosition = params.itemStartY - slotIndex * params.itemSpacing;

                // Z-fighting 修复
                float zFightOff = getZFightOffset(slotIndex);

                poseStack.translate(params.itemOffsetX, yPosition + zFightOff, params.itemOffsetZ);

                // ★ 物品也做XZ缩小处理：X和Z用itemScale，Y保持或稍大
                // 这里物品本身不需要额外拉伸Y，只需整体缩小即可
                poseStack.scale(params.itemScale, params.itemScale, params.itemScale);

                BakedModel itemModel = itemRenderer.getModel(slotItem, minecraft.level, null, 0);
                boolean isBlockModel = itemModel.isGui3d();

                if (isBlockModel) {
                    poseStack.scale(BLOCK_ITEM_SCALE_FACTOR, BLOCK_ITEM_SCALE_FACTOR, BLOCK_ITEM_SCALE_FACTOR);
                    if (slotIndex % 2 == 1) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(180));
                    }
                } else {
                    if (slotIndex % 2 == 0) {
                        poseStack.mulPose(Axis.YP.rotationDegrees(180));
                    }
                }

                BbqRenderHelper.renderWithSeasonings(
                        itemRenderer,
                        slotItem, bbqStick,
                        itemModel,
                        poseStack, buffer, packedLight,
                        OverlayTexture.NO_OVERLAY
                );
            }
            poseStack.popPose();
        }
    }

    // ==============================================================
    //  场景参数选择
    // ==============================================================
    private DisplayParams getParamsForContext(ItemDisplayContext context) {
        return switch (context) {
            case GUI -> new DisplayParams(
                    GUI_STICK_OFFSET_X, GUI_STICK_OFFSET_Y, GUI_STICK_OFFSET_Z,
                    GUI_STICK_SCALE_XZ, GUI_STICK_SCALE_Y,
                    GUI_ITEM_START_Y, GUI_ITEM_OFFSET_X, GUI_ITEM_SPACING,
                    GUI_ITEM_OFFSET_Z, GUI_ITEM_SCALE
            );
            case GROUND -> new DisplayParams(
                    GROUND_STICK_OFFSET_X, GROUND_STICK_OFFSET_Y, GROUND_STICK_OFFSET_Z,
                    GROUND_STICK_SCALE_XZ, GROUND_STICK_SCALE_Y,
                    GROUND_ITEM_START_Y, GROUND_ITEM_OFFSET_X, GROUND_ITEM_SPACING,
                    GROUND_ITEM_OFFSET_Z, GROUND_ITEM_SCALE
            );
            case FIXED -> new DisplayParams(
                    FIXED_STICK_OFFSET_X, FIXED_STICK_OFFSET_Y, FIXED_STICK_OFFSET_Z,
                    FIXED_STICK_SCALE_XZ, FIXED_STICK_SCALE_Y,
                    FIXED_ITEM_START_Y, FIXED_ITEM_OFFSET_X, FIXED_ITEM_SPACING,
                    FIXED_ITEM_OFFSET_Z, FIXED_ITEM_SCALE
            );
            default -> new DisplayParams(
                    STICK_OFFSET_X, STICK_OFFSET_Y, STICK_OFFSET_Z,
                    STICK_SCALE_XZ, STICK_SCALE_Y,
                    ITEM_START_Y, ITEM_OFFSET_X, ITEM_SPACING,
                    ITEM_OFFSET_Z, ITEM_SCALE
            );
        };
    }

    // ==============================================================
    //  参数容器（字段名已更新）
    // ==============================================================
    private static class DisplayParams {
        final float stickOffsetX, stickOffsetY, stickOffsetZ;
        final float stickScaleXZ;  // ★ XZ横截面缩放
        final float stickScaleY;   // ★ Y轴拉伸倍率
        final float itemStartY, itemOffsetX, itemSpacing, itemOffsetZ, itemScale;

        DisplayParams(float stickOffsetX, float stickOffsetY, float stickOffsetZ,
                      float stickScaleXZ, float stickScaleY,
                      float itemStartY, float itemOffsetX, float itemSpacing,
                      float itemOffsetZ, float itemScale) {
            this.stickOffsetX = stickOffsetX;
            this.stickOffsetY = stickOffsetY;
            this.stickOffsetZ = stickOffsetZ;
            this.stickScaleXZ = stickScaleXZ;
            this.stickScaleY = stickScaleY;
            this.itemStartY = itemStartY;
            this.itemOffsetX = itemOffsetX;
            this.itemSpacing = itemSpacing;
            this.itemOffsetZ = itemOffsetZ;
            this.itemScale = itemScale;
        }
    }

    // ==============================================================
    //  模型加载
    // ==============================================================
    private BakedModel getStickModel() {
        if (!modelCached) {
            modelCached = true;
            ResourceLocation modelLocation = new ResourceLocation(
                    Hqbdh_user_defined.MODID, "item/bbq_stick_base");
            cachedStickModel = minecraft.getModelManager().getModel(modelLocation);

            if (cachedStickModel == null || cachedStickModel == minecraft.getModelManager().getMissingModel()) {
                ResourceLocation blockModelLocation = new ResourceLocation(
                        Hqbdh_user_defined.MODID, "block/bbq_stick");
                cachedStickModel = minecraft.getModelManager().getModel(blockModelLocation);
            }

            if (cachedStickModel == null || cachedStickModel == minecraft.getModelManager().getMissingModel()) {
                System.err.println("[BbqStickRenderer] 警告: 无法加载签子模型!");
            }
        }
        return cachedStickModel;
    }
}
