package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.cutt_promix.hqbdh_user_defined.item.BbqStickItem;
import org.cutt_promix.hqbdh_user_defined.util.SeasoningType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BBQ 渲染共享工具类（立即渲染版）。
 */
public final class BbqRenderHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger("BbqRenderHelper");
    private static final boolean DEBUG = false;
    private static int debugCounter = 0;
    private static final int DEBUG_INTERVAL = 1200;

    /** 默认光照值 */
    private static final int FULL_BRIGHT = 4194368;

    private static MultiBufferSource.BufferSource immediateBuffer = null;

    private BbqRenderHelper() {}

    private static MultiBufferSource.BufferSource getImmediateBuffer() {
        if (immediateBuffer == null) {
            Map<RenderType, BufferBuilder> fixedBuffers = new HashMap<>();
            immediateBuffer = MultiBufferSource.immediateWithBuffers(
                    fixedBuffers, new BufferBuilder(1024));
        }
        return immediateBuffer;
    }

    /**
     * 渲染物品 + 调味料叠加层（动态油光 / 反向动态油光 / 静态粉末）。
     */
    public static void renderWithSeasonings(
            ItemRenderer renderer,
            ItemStack itemStack,
            ItemStack bbqStick,
            BakedModel model,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int light,
            int overlay
    ) {
        if (itemStack.isEmpty()) return;

        // 判断是否需要叠加层
        boolean needsOverlay = false;
        List<SeasoningType> seasonings = null;

        if (bbqStick != null && !bbqStick.isEmpty()
                && BbqStickItem.shouldRenderOilGlint(bbqStick)) {
            seasonings = BbqStickItem.getAppliedSeasonings(bbqStick);
            needsOverlay = seasonings != null && !seasonings.isEmpty();
        }

        // 进一步检查：是否至少有一个调味料有纹理
        if (needsOverlay) {
            boolean anyHasTexture = false;
            for (SeasoningType type : seasonings) {
                if (type.hasGlint()) {
                    anyHasTexture = true;
                    break;
                }
            }
            needsOverlay = anyHasTexture;
        }

        if (!needsOverlay) {
            // 无叠加层 → 直接渲染 quads
            RenderType baseType = getBaseRenderType(itemStack, model);
            VertexConsumer baseConsumer;
            if (itemStack.hasFoil()) {
                baseConsumer = ItemRenderer.getFoilBufferDirect(
                        buffer, baseType, true, true);
            } else {
                baseConsumer = buffer.getBuffer(baseType);
            }
            poseStack.pushPose();
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            renderAllQuads(poseStack, baseConsumer, model, light, overlay);
            poseStack.popPose();
            return;
        }

        // ===== 有叠加层：使用立即渲染模式 =====
        MultiBufferSource.BufferSource immBuf = getImmediateBuffer();

        // 预计算两种光照值
        int normalGlintLight = SeasoningRenderTypes.calculateGlintLight(light);
        int inverseGlintLight = SeasoningRenderTypes.calculateInverseGlintLight(light);

        if (DEBUG && (debugCounter++ % DEBUG_INTERVAL == 0)) {
            LOGGER.info("[BBQ调试] 立即渲染, item={}, seasonings={}, normalLight={}, inverseLight={}",
                    itemStack.getItem(), seasonings, normalGlintLight, inverseGlintLight);
        }

        poseStack.pushPose();
        {
            // 居中
            poseStack.translate(-0.5F, -0.5F, -0.5F);

            // ===== 步骤1：渲染基础层 =====
            RenderType baseType = getBaseRenderType(itemStack, model);
            VertexConsumer baseConsumer = immBuf.getBuffer(baseType);
            renderAllQuads(poseStack, baseConsumer, model, light, overlay);

            // ===== 步骤2：立即提交基础层 =====
            immBuf.endBatch();

            // ===== 步骤3：分层渲染叠加层 =====
            float dynamicOffsetU = SeasoningRenderTypes.getGlintOffsetU();
            float dynamicOffsetV = SeasoningRenderTypes.getGlintOffsetV();
            float dynamicScale = SeasoningRenderTypes.getGlintScale();
            float staticScale = SeasoningRenderTypes.getStaticScale();

            // --- 步骤3a：渲染所有静态粉末层 ---
            int layerIndex = 0;
            boolean hasStaticLayers = false;
            for (SeasoningType type : seasonings) {
                if (!type.hasGlint() || !type.isStatic()) {
                    layerIndex++;
                    continue;
                }
                ResourceLocation texLoc = type.getTextureLocation();
                if (texLoc == null) {
                    layerIndex++;
                    continue;
                }

                RenderType staticType = SeasoningRenderTypes.getSeasoningStatic(texLoc, layerIndex);
                VertexConsumer staticConsumer = immBuf.getBuffer(staticType);
                renderAllQuadsWithStaticUV(
                        poseStack, staticConsumer, model,
                        normalGlintLight, OverlayTexture.NO_OVERLAY,
                        staticScale);
                hasStaticLayers = true;
                layerIndex++;
            }
            if (hasStaticLayers) {
                immBuf.endBatch();
            }

            // --- 步骤3b：渲染所有动态油光层（正向 + 反向）---
            layerIndex = 0;
            for (SeasoningType type : seasonings) {
                if (!type.hasGlint() || !type.isDynamic()) {
                    layerIndex++;
                    continue;
                }
                ResourceLocation texLoc = type.getTextureLocation();
                if (texLoc == null) {
                    layerIndex++;
                    continue;
                }

                // 根据是否反向选择不同的 RenderType 和光照值
                RenderType glintType;
                int glintLightToUse;

                if (type.isDynamicInverse()) {
                    // 反向动态油光：环境越暗越亮
                    glintType = SeasoningRenderTypes.getSeasoningGlintInverse(texLoc, layerIndex);
                    glintLightToUse = inverseGlintLight;
                } else {
                    // 正向动态油光：环境越亮越亮
                    glintType = SeasoningRenderTypes.getSeasoningGlint(texLoc, layerIndex);
                    glintLightToUse = normalGlintLight;
                }

                VertexConsumer glintConsumer = immBuf.getBuffer(glintType);
                renderAllQuadsWithUVScroll(
                        poseStack, glintConsumer, model,
                        glintLightToUse, OverlayTexture.NO_OVERLAY,
                        dynamicOffsetU, dynamicOffsetV, dynamicScale);

                layerIndex++;
            }

            // ===== 步骤4：提交油光层 =====
            immBuf.endBatch();
        }
        poseStack.popPose();
    }

    private static RenderType getBaseRenderType(ItemStack stack, BakedModel model) {
        return net.minecraft.client.renderer.Sheets.translucentCullBlockSheet();
    }

    // ===== 标准 BLOCK 格式渲染（基础层）=====
    private static void renderAllQuads(
            PoseStack poseStack, VertexConsumer consumer,
            BakedModel model, int light, int overlay
    ) {
        PoseStack.Pose pose = poseStack.last();
        RandomSource random = RandomSource.create();
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            List<BakedQuad> quads = model.getQuads(null, direction, random);
            for (BakedQuad quad : quads) {
                consumer.putBulkData(pose, quad, 1.0f, 1.0f, 1.0f, light, overlay);
            }
        }
        random.setSeed(42L);
        List<BakedQuad> generalQuads = model.getQuads(null, null, random);
        for (BakedQuad quad : generalQuads) {
            consumer.putBulkData(pose, quad, 1.0f, 1.0f, 1.0f, light, overlay);
        }
    }

    // ===== BLOCK 格式 + UV 滚动渲染（动态油光层，正向和反向共用）=====
    private static void renderAllQuadsWithUVScroll(
            PoseStack poseStack, VertexConsumer consumer,
            BakedModel model, int light, int overlay,
            float offsetU, float offsetV, float scale
    ) {
        PoseStack.Pose pose = poseStack.last();
        RandomSource random = RandomSource.create();
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            List<BakedQuad> quads = model.getQuads(null, direction, random);
            for (BakedQuad quad : quads) {
                BakedQuad scrolledQuad = createDynamicUVQuad(quad, offsetU, offsetV, scale);
                consumer.putBulkData(pose, scrolledQuad, 1.0f, 1.0f, 1.0f, light, overlay);
            }
        }
        random.setSeed(42L);
        List<BakedQuad> generalQuads = model.getQuads(null, null, random);
        for (BakedQuad quad : generalQuads) {
            BakedQuad scrolledQuad = createDynamicUVQuad(quad, offsetU, offsetV, scale);
            consumer.putBulkData(pose, scrolledQuad, 1.0f, 1.0f, 1.0f, light, overlay);
        }
    }

    // ===== BLOCK 格式 + 固定 UV 渲染（静态粉末层）=====
    private static void renderAllQuadsWithStaticUV(
            PoseStack poseStack, VertexConsumer consumer,
            BakedModel model, int light, int overlay,
            float scale
    ) {
        PoseStack.Pose pose = poseStack.last();
        RandomSource random = RandomSource.create();
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            List<BakedQuad> quads = model.getQuads(null, direction, random);
            for (BakedQuad quad : quads) {
                BakedQuad staticQuad = createStaticUVQuad(quad, scale);
                consumer.putBulkData(pose, staticQuad, 1.0f, 1.0f, 1.0f, light, overlay);
            }
        }
        random.setSeed(42L);
        List<BakedQuad> generalQuads = model.getQuads(null, null, random);
        for (BakedQuad quad : generalQuads) {
            BakedQuad staticQuad = createStaticUVQuad(quad, scale);
            consumer.putBulkData(pose, staticQuad, 1.0f, 1.0f, 1.0f, light, overlay);
        }
    }

    /**
     * 创建动态 UV 的 BakedQuad 副本。
     */
    private static BakedQuad createDynamicUVQuad(
            BakedQuad original, float offsetU, float offsetV, float scale
    ) {
        int[] originalData = original.getVertices();
        int[] newData = originalData.clone();
        for (int i = 0; i < 4; i++) {
            int baseIdx = i * 8;
            float posX = Float.intBitsToFloat(newData[baseIdx]);
            float posY = Float.intBitsToFloat(newData[baseIdx + 1]);
            float posZ = Float.intBitsToFloat(newData[baseIdx + 2]);
            float genU = posX + posZ * 0.3f;
            float genV = posY + posZ * 0.7f;
            float newU = (genU * scale) - offsetU;
            float newV = (genV * scale) + offsetV;
            newData[baseIdx + 4] = Float.floatToRawIntBits(newU);
            newData[baseIdx + 5] = Float.floatToRawIntBits(newV);
        }
        return new BakedQuad(
                newData,
                original.getTintIndex(),
                original.getDirection(),
                original.getSprite(),
                original.isShade()
        );
    }

    /**
     * 创建静态 UV 的 BakedQuad 副本。
     */
    private static BakedQuad createStaticUVQuad(
            BakedQuad original, float scale
    ) {
        int[] originalData = original.getVertices();
        int[] newData = originalData.clone();
        for (int i = 0; i < 4; i++) {
            int baseIdx = i * 8;
            float posX = Float.intBitsToFloat(newData[baseIdx]);
            float posY = Float.intBitsToFloat(newData[baseIdx + 1]);
            float posZ = Float.intBitsToFloat(newData[baseIdx + 2]);
            float genU = posX + posZ * 0.3f;
            float genV = posY + posZ * 0.7f;
            float newU = genU * scale;
            float newV = genV * scale;
            newData[baseIdx + 4] = Float.floatToRawIntBits(newU);
            newData[baseIdx + 5] = Float.floatToRawIntBits(newV);
        }
        return new BakedQuad(
                newData,
                original.getTintIndex(),
                original.getDirection(),
                original.getSprite(),
                original.isShade()
        );
    }
}