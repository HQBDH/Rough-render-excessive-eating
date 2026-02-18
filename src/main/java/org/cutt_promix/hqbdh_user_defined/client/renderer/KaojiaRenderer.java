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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.blockentity.KaojiaBlockEntity;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.List;

public class KaojiaRenderer implements BlockEntityRenderer<KaojiaBlockEntity> {

    private final ItemRenderer itemRenderer;
    private BakedModel cachedStickModel = null;
    private boolean modelCached = false;

    private static final float STICK_Y_OFFSET = -0.03f;//0.53f
    private static final float STICK_X_OFFSET = 0.0f;//-0.55f原来
    private static final float STICK_Z_OFFSET = -0.08f;//-0.58f,0.18
    private static final float STICK_SCALE = 1.1f;

    private static final float GRILL_HEIGHT = 0.86f;

    private static final float ITEM_START_OFFSET = -0.3f;
    private static final float ITEM_SPACING = 0.2f;
    private static final float ITEM_HEIGHT = -0.12f;
    private static final float ITEM_SCALE = 0.3f;

    private static final float Z_FIGHT_OFFSET = 0.003f;
    private static final float[] Z_FIGHT_PATTERN = {0f, 1f, -1f, 1f, 0f, -1f};
    public KaojiaRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }
    private static float getZFightOffset(int slotIndex) {
        int patternIndex = slotIndex % Z_FIGHT_PATTERN.length;
        return Z_FIGHT_PATTERN[patternIndex] * Z_FIGHT_OFFSET;
    }
    @Override
    public void render(KaojiaBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack displayItem = blockEntity.getDisplayItem();
        if (displayItem.isEmpty()) return;

        Level level = blockEntity.getLevel();
        if (level == null) return;

        Direction itemDirection = blockEntity.getItemDirection();
        BlockPos pos = blockEntity.getBlockPos();
        int light = getLightLevel(level, pos);

        poseStack.pushPose();
        {
            poseStack.translate(0.5, GRILL_HEIGHT, 0.5);
            float rotation = getRotationForDirection(itemDirection);
            poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

            if (displayItem.getItem() == ModItems.BBQ_STICK.get()) {
                renderBbqStickOnGrill(displayItem, poseStack, bufferSource, light, level);
            } else {
                renderNormalItem(displayItem, poseStack, bufferSource, light, level);
            }
        }
        poseStack.popPose();
    }

    private void renderBbqStickOnGrill(ItemStack bbqStick, PoseStack poseStack,
                                       MultiBufferSource bufferSource, int light, Level level) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel stickModel = getStickModel();

        // ===== 签子本体 + 油光 =====
        poseStack.pushPose();
        {
            poseStack.translate(STICK_X_OFFSET, STICK_Y_OFFSET, STICK_Z_OFFSET);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            poseStack.scale(STICK_SCALE, STICK_SCALE, STICK_SCALE);

            if (stickModel != null && stickModel != mc.getModelManager().getMissingModel()) {
                // 不再调用 renderItemWithSeasonings（会 applyTransform）
                // 使用新的统一方法
                BbqRenderHelper.renderWithSeasonings(
                        itemRenderer,
                        bbqStick, bbqStick,
                        stickModel,
                        poseStack, bufferSource, light,
                        OverlayTexture.NO_OVERLAY
                );
            }
        }
        poseStack.popPose();

        // ===== 签子上的食材 + 油光 =====
        List<ItemStack> slotItems = BbqStickItem.getSlotItems(bbqStick);
        for (int i = 0; i < slotItems.size(); i++) {
            ItemStack slotItem = slotItems.get(i);
            if (slotItem.isEmpty()) continue;

            poseStack.pushPose();
            {
                float offsetAlongStick = ITEM_START_OFFSET + i * ITEM_SPACING;
                poseStack.translate(0, ITEM_HEIGHT + 0.1, offsetAlongStick);
                poseStack.mulPose(Axis.XP.rotationDegrees(90));
                poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);

                BakedModel slotModel = itemRenderer.getModel(slotItem, level, null, 0);
                boolean isBlockModel = slotModel.isGui3d();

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
                        slotModel,
                        poseStack, bufferSource, light,
                        OverlayTexture.NO_OVERLAY
                );
            }
            poseStack.popPose();
        }
    }

    private void renderNormalItem(ItemStack displayItem, PoseStack poseStack,
                                  MultiBufferSource bufferSource, int light, Level level) {
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        poseStack.scale(0.5f, 0.5f, 0.5f);
        itemRenderer.renderStatic(displayItem, ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, poseStack, bufferSource, level, 0);
    }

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
            case SOUTH -> -180;
            case WEST -> -90;
            case NORTH -> 0;
            case EAST -> 90;
            default -> 0;
        };
    }

    private int getLightLevel(Level level, BlockPos pos) {
        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(LightLayer.SKY, pos);
        return LightTexture.pack(blockLight, skyLight);
    }
}