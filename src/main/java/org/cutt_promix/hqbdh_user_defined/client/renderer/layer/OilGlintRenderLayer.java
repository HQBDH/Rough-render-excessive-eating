package org.cutt_promix.hqbdh_user_defined.client.renderer.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.effect.ModMobEffects;

/**
 * 油光渲染层 - 优化版本
 */
public class OilGlintRenderLayer<T extends LivingEntity, M extends EntityModel<T>>
        extends RenderLayer<T, M> {

    private static final ResourceLocation OIL_GLINT_TEXTURE =
            new ResourceLocation(Hqbdh_user_defined.MODID, "textures/misc/oil_enchanted_glint_entity_wave.png");

    public OilGlintRenderLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {

        // ✅ 先检查效果注册是否成功
        if (ModMobEffects.OIL_SOAKED == null || ModMobEffects.OIL_SOAKED.get() == null) {
            return;
        }

        // 检查实体是否有油浸效果
        if (!entity.hasEffect(ModMobEffects.OIL_SOAKED.get())) {
            return;
        }

        // 获取模型
        M model = this.getParentModel();

        // 计算动态UV偏移
        float time = (entity.tickCount + partialTick) * 0.01F;

        // 使用能量漩涡渲染类型
        VertexConsumer vertexConsumer = buffer.getBuffer(
                RenderType.energySwirl(OIL_GLINT_TEXTURE, time % 1.0F, time * 0.5F % 1.0F));

        // 渲染油光层
        poseStack.pushPose();
        {
            // 略微放大以避免Z-fighting
            poseStack.scale(1.01F, 1.01F, 1.01F);

            // 渲染模型 - 金黄色半透明
            model.renderToBuffer(
                    poseStack,
                    vertexConsumer,
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    1.0F,   // R
                    0.85F,  // G
                    0.2F,   // B
                    0.4F    // A
            );
        }
        poseStack.popPose();
    }
}
