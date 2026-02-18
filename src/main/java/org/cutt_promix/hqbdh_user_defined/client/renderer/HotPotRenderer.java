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
import org.cutt_promix.hqbdh_user_defined.blockentity.HotPotBlockEntity;
import org.cutt_promix.hqbdh_user_defined.blockentity.HotPotBlockEntity.LayerType;
import org.cutt_promix.hqbdh_user_defined.blockentity.TrajectoryHelper;

/**
 * 火锅方块渲染器
 *
 * 渲染逻辑极其简单：
 * 1. 获取层级类型
 * 2. 获取平滑进度
 * 3. 调用 TrajectoryHelper 计算位置
 * 4. 渲染物品
 *
 * 所有轨迹逻辑都在 TrajectoryHelper 中统一定义
 */
public class HotPotRenderer implements BlockEntityRenderer<HotPotBlockEntity> {

    private final ItemRenderer itemRenderer;

    public HotPotRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(HotPotBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {

        LayerType layerType = blockEntity.getLayerType();
        ItemStack stack1 = blockEntity.getStack1();
        ItemStack stack2 = blockEntity.getStack2();

        // 渲染 Stack1
        if (!stack1.isEmpty()) {
            float progress = blockEntity.getSmoothedStack1Progress(partialTick);
            float[] pos = TrajectoryHelper.getStack1Position(layerType, progress);
            renderItem(poseStack, buffer, stack1, pos[0], pos[1], pos[2], packedLight, packedOverlay);
        }

        // 渲染 Stack2
        if (!stack2.isEmpty()) {
            float progress = blockEntity.getSmoothedStack2Progress(partialTick);
            float[] pos = TrajectoryHelper.getStack2Position(layerType, progress);
            renderItem(poseStack, buffer, stack2, pos[0], pos[1], pos[2], packedLight, packedOverlay);
        }
    }

    /**
     * 在指定位置渲染一个物品
     */
    private void renderItem(PoseStack poseStack, MultiBufferSource buffer, ItemStack stack,
                            float x, float y, float z, int packedLight, int packedOverlay) {
        poseStack.pushPose();

        poseStack.translate(x, y, z);
        poseStack.scale(0.35f, 0.35f, 0.35f);

        // 缓慢旋转
        long time = System.currentTimeMillis();
        float rotation = (time % 7200) / 20.0f;
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, packedOverlay,
                poseStack, buffer, null, 0);

        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(HotPotBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}