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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.cutt_promix.hqbdh_user_defined.block.SmeltingStationBlock;
import org.cutt_promix.hqbdh_user_defined.blockentity.SmeltingStationBlockEntity;

public class SmeltingStationRenderer implements BlockEntityRenderer<SmeltingStationBlockEntity> {
    private final ItemRenderer itemRenderer;

    public SmeltingStationRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(SmeltingStationBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {

        ItemStack displayItem;

        // 优先显示产物，否则显示输入物品
        if (!blockEntity.getOutputItem().isEmpty()) {
            displayItem = blockEntity.getOutputItem();
        } else if (!blockEntity.getInputItem().isEmpty()) {
            displayItem = blockEntity.getInputItem();
        } else {
            return; // 没有物品则不渲染
        }

        Level level = blockEntity.getLevel();
        if (level == null) return;

        BlockState state = blockEntity.getBlockState();
        Direction facing = state.getValue(SmeltingStationBlock.FACING);

        poseStack.pushPose();

        // 移动到方块顶部中心（碰撞箱为16x16x16，所以Y=1.0是顶部）
        // 紧贴顶部上方，稍微上移一点避免z-fighting
        poseStack.translate(0.5, 1.05, 0.5);

        // 根据方块朝向旋转物品
        float rotation = switch (facing) {
            case NORTH -> 0;
            case SOUTH -> 180;
            case WEST -> 90;
            case EAST -> -90;
            default -> 0;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        // 让物品平躺在顶部
        poseStack.mulPose(Axis.XP.rotationDegrees(90));

        // 缩放物品
        poseStack.scale(0.5f, 0.5f, 0.5f);

        // 如果正在熔炼，添加轻微的浮动动画
        if (blockEntity.isSmelting()) {
            float time = (level.getGameTime() + partialTick) * 0.1f;
            poseStack.translate(0, Math.sin(time) * 0.05, 0);
        }

        // 获取光照
        BlockPos pos = blockEntity.getBlockPos();
        int light = getLightLevel(level, pos.above());

        // 渲染物品
        itemRenderer.renderStatic(displayItem, ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, poseStack, bufferSource, level, 0);

        poseStack.popPose();
    }

    private int getLightLevel(Level level, BlockPos pos) {
        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(LightLayer.SKY, pos);
        return LightTexture.pack(blockLight, skyLight);
    }
}
