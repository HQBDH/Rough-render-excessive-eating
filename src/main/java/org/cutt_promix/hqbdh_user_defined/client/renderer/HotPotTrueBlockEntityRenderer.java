package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.cutt_promix.hqbdh_user_defined.blockentity.HotPotTrueBlockEntity;

/**
 * HotPotTrue方块实体渲染器
 *
 * 两个物品渲染在方块底部Y=0.2f的位置
 * stack1在偏NW方向 (0.35, 0.2, 0.35)
 * stack2在偏SE方向 (0.65, 0.2, 0.65)
 * 物品平放（绕X轴旋转90度）并缩小
 */
public class HotPotTrueBlockEntityRenderer implements BlockEntityRenderer<HotPotTrueBlockEntity> {

    private final ItemRenderer itemRenderer;

    public HotPotTrueBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(HotPotTrueBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {

        ItemStack stack1 = blockEntity.getStack1();
        ItemStack stack2 = blockEntity.getStack2();

        // 渲染Stack1 - 偏NW方向
        if (!stack1.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.35, 0.2, 0.35);
            poseStack.mulPose(Axis.XP.rotationDegrees(90)); // 平放
            poseStack.mulPose(Axis.ZP.rotationDegrees(30));  // 略微旋转避免重叠
            poseStack.scale(0.4f, 0.4f, 0.4f);
            itemRenderer.renderStatic(stack1, ItemDisplayContext.FIXED,
                    packedLight, packedOverlay, poseStack, bufferSource,
                    blockEntity.getLevel(), 0);
            poseStack.popPose();
        }

        // 渲染Stack2 - 偏SE方向
        if (!stack2.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.65, 0.2, 0.65);
            poseStack.mulPose(Axis.XP.rotationDegrees(90)); // 平放
            poseStack.mulPose(Axis.ZP.rotationDegrees(-20)); // 略微旋转
            poseStack.scale(0.4f, 0.4f, 0.4f);
            itemRenderer.renderStatic(stack2, ItemDisplayContext.FIXED,
                    packedLight, packedOverlay, poseStack, bufferSource,
                    blockEntity.getLevel(), 0);
            poseStack.popPose();
        }
    }
}