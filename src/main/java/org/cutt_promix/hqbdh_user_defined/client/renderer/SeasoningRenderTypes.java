package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 自定义调味料 RenderType 工厂。
 *
 * 提供三种叠加层 RenderType：
 * 1. 动态油光层（getSeasoningGlint）：UV 随时间滚动的半透明叠加
 * 2. 反向动态油光层（getSeasoningGlintInverse）：同上，但环境越暗越亮
 * 3. 静态粉末层（getSeasoningStatic）：UV 固定的不透明覆盖
 */
public class SeasoningRenderTypes extends RenderType {

    /** 动态油光层缓存 */
    private static final Map<String, RenderType> DYNAMIC_CACHE = new ConcurrentHashMap<>();
    /** 反向动态油光层缓存 */
    private static final Map<String, RenderType> DYNAMIC_INVERSE_CACHE = new ConcurrentHashMap<>();
    /** 静态粉末层缓存 */
    private static final Map<String, RenderType> STATIC_CACHE = new ConcurrentHashMap<>();

    // 正向光照映射范围（环境越亮越亮）
    private static final int MIN_GLINT_LEVEL = 4;
    private static final int MAX_GLINT_LEVEL = 9;

    // 反向光照映射范围（环境越暗越亮）
    private static final int MIN_INVERSE_GLINT_LEVEL = 4;
    private static final int MAX_INVERSE_GLINT_LEVEL = 9;

    private SeasoningRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                 int bufferSize, boolean affectsCrumbling, boolean sortOnUpload,
                                 Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    // ==================== 动态油光层 ====================

    /**
     * 获取动态油光层 RenderType（UV 随时间滚动）。
     */
    public static RenderType getSeasoningGlint(ResourceLocation texture, int layerIndex) {
        if (texture == null) {
            throw new IllegalArgumentException("SeasoningRenderTypes: texture 不可为 null");
        }
        String cacheKey = "dynamic#" + texture + "#" + layerIndex;
        return DYNAMIC_CACHE.computeIfAbsent(cacheKey,
                key -> createDynamicOverlayType(texture, layerIndex));
    }

    // ==================== 反向动态油光层 ====================

    /**
     * 获取反向动态油光层 RenderType（UV 随时间滚动，与正向使用相同 RenderType 结构）。
     * 光照反转在 BbqRenderHelper 中计算，这里只是独立缓存以确保 RenderType 名称唯一。
     */
    public static RenderType getSeasoningGlintInverse(ResourceLocation texture, int layerIndex) {
        if (texture == null) {
            throw new IllegalArgumentException("SeasoningRenderTypes: texture 不可为 null");
        }
        String cacheKey = "dynamic_inverse#" + texture + "#" + layerIndex;
        return DYNAMIC_INVERSE_CACHE.computeIfAbsent(cacheKey,
                key -> createDynamicInverseOverlayType(texture, layerIndex));
    }

    // ==================== 静态粉末层 ====================

    /**
     * 获取静态粉末层 RenderType（UV 固定不动，不透明覆盖）。
     */
    public static RenderType getSeasoningStatic(ResourceLocation texture, int layerIndex) {
        if (texture == null) {
            throw new IllegalArgumentException("SeasoningRenderTypes: texture 不可为 null");
        }
        String cacheKey = "static#" + texture + "#" + layerIndex;
        return STATIC_CACHE.computeIfAbsent(cacheKey,
                key -> createStaticOverlayType(texture, layerIndex));
    }

    // ==================== 动态油光层 RenderType 创建 ====================

    private static RenderType createDynamicOverlayType(ResourceLocation texture, int layerIndex) {
        CompositeState state = CompositeState.builder()
                .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(texture, true, false))
                .setTransparencyState(GLINT_TRANSPARENCY)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(EQUAL_DEPTH_TEST)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setLayeringState(NO_LAYERING)
                .createCompositeState(false);

        return RenderType.create(
                "seasoning_glint_" + layerIndex + "_" + texture.getPath().hashCode(),
                DefaultVertexFormat.BLOCK,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                state
        );
    }

    // ==================== 反向动态油光层 RenderType 创建 ====================

    /**
     * 反向动态油光层与正向结构完全相同。
     * 光照反转逻辑在 BbqRenderHelper.calculateInverseGlintLight() 中处理。
     */
    private static RenderType createDynamicInverseOverlayType(ResourceLocation texture, int layerIndex) {
        CompositeState state = CompositeState.builder()
                .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(texture, true, false))
                .setTransparencyState(GLINT_TRANSPARENCY)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(EQUAL_DEPTH_TEST)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setLayeringState(NO_LAYERING)
                .createCompositeState(false);

        return RenderType.create(
                "seasoning_glint_inverse_" + layerIndex + "_" + texture.getPath().hashCode(),
                DefaultVertexFormat.BLOCK,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                state
        );
    }

    // ==================== 静态粉末层 RenderType 创建 ====================

    private static RenderType createStaticOverlayType(ResourceLocation texture, int layerIndex) {
        CompositeState state = CompositeState.builder()
                .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setWriteMaskState(COLOR_WRITE)
                .setDepthTestState(EQUAL_DEPTH_TEST)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setLayeringState(NO_LAYERING)
                .createCompositeState(false);

        return RenderType.create(
                "seasoning_static_" + layerIndex + "_" + texture.getPath().hashCode(),
                DefaultVertexFormat.BLOCK,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                state
        );
    }

    // ==================== 光照计算 ====================

    /**
     * 正向光照计算（环境越亮，油光层越亮）。
     * 已从 BbqRenderHelper 移至此处统一管理。
     */
    public static int calculateGlintLight(int envLight) {
        int blockLight = LightTexture.block(envLight);
        int skyLight = LightTexture.sky(envLight);
        int envLevel = Math.max(blockLight, skyLight);

        int glintLevel = MIN_GLINT_LEVEL
                + (MAX_GLINT_LEVEL - MIN_GLINT_LEVEL) * envLevel / 15;
        glintLevel = Math.max(MIN_GLINT_LEVEL, Math.min(MAX_GLINT_LEVEL, glintLevel));
        return LightTexture.pack(glintLevel, glintLevel);
    }

    /**
     * 反向光照计算（环境越暗，油光层越亮）。
     *
     * 映射逻辑：
     * - 环境光 0（全黑）  → 输出 MAX_INVERSE_GLINT_LEVEL（最亮）
     * - 环境光 15（全亮） → 输出 MIN_INVERSE_GLINT_LEVEL（最暗）
     *
     * 这使得铀调味料在黑暗中发出明亮的绿色辉光，
     * 而在明亮环境中辉光变得微弱。
     */
    public static int calculateInverseGlintLight(int envLight) {
        int blockLight = LightTexture.block(envLight);
        int skyLight = LightTexture.sky(envLight);
        int envLevel = Math.max(blockLight, skyLight);

        // 反转：envLevel=0 → MAX, envLevel=15 → MIN
        int glintLevel = MAX_INVERSE_GLINT_LEVEL
                - (MAX_INVERSE_GLINT_LEVEL - MIN_INVERSE_GLINT_LEVEL) * envLevel / 15;
        glintLevel = Math.max(MIN_INVERSE_GLINT_LEVEL, Math.min(MAX_INVERSE_GLINT_LEVEL, glintLevel));
        return LightTexture.pack(glintLevel, glintLevel);
    }

    // ==================== UV 动画参数 ====================

    /**
     * UV 偏移量（U 方向），随时间变化。
     */
    public static float getGlintOffsetU() {
        double speed = Minecraft.getInstance().options.glintSpeed().get();
        long time = (long) ((double) Util.getMillis() * speed * 8.0);
        return (float) (time % 31250L) / 31250.0F;
    }

    /**
     * UV 偏移量（V 方向），随时间变化。
     */
    public static float getGlintOffsetV() {
        double speed = Minecraft.getInstance().options.glintSpeed().get();
        long time = (long) ((double) Util.getMillis() * speed * 8.0);
        return (float) (time % 9375L) / 9375.0F;
    }

    /**
     * 动态油光 UV 缩放因子。
     */
    public static float getGlintScale() {
        return 0.64F;
    }

    /**
     * 静态粉末 UV 缩放因子。
     */
    public static float getStaticScale() {
        return 0.8F;
    }

    // ==================== 缓存管理 ====================

    public static void clearCache() {
        DYNAMIC_CACHE.clear();
        DYNAMIC_INVERSE_CACHE.clear();
        STATIC_CACHE.clear();
    }
}