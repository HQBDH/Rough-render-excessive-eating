package org.cutt_promix.hqbdh_user_defined.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.cutt_promix.hqbdh_user_defined.util.SeasoningType;

import java.util.HashMap;
import java.util.Map;

/**
 * 油光渲染类型 - MC 1.20.1
 *
 * ★★★ 最终完美版 ★★★
 *
 * 核心配置：
 * - RENDERTYPE_ENTITY_GLINT_SHADER：实体附魔着色器
 * - ENTITY_GLINT_TEXTURING：让 128x128 纹理产生滚动效果
 * - EQUAL_DEPTH_TEST：像素级对齐，防止油光溢出纹理边缘
 * - VIEW_OFFSET_Z_LAYERING：原版解决 Z-Fighting 的方案
 * - COLOR_WRITE：只写颜色，不写深度
 */
public class OilGlintRenderTypes extends RenderType {

    private static final Map<SeasoningType, RenderType> GLINT_CACHE = new HashMap<>();
    private static final Map<SeasoningType, RenderType> DIRECT_GLINT_CACHE = new HashMap<>();
    private static final Map<SeasoningType, RenderType> ENTITY_GLINT_CACHE = new HashMap<>();

    private OilGlintRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                int bufferSize, boolean affectsCrumbling, boolean sortOnUpload,
                                Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    // ==================== 公开 API ====================

    /**
     * 普通油光（手持、掉落物）
     */
    public static RenderType getGlint(SeasoningType type) {
        return GLINT_CACHE.computeIfAbsent(type, t ->
                createGlintType("oil_glint_" + t.getName(), t.getTextureLocation())
        );
    }

    // ==================== 核心配置 ====================

    /**
     * 普通油光（手持、掉落物）
     */
    private static RenderType createGlintType(String name, ResourceLocation texture) {
        if (texture == null) {
            texture = new ResourceLocation("hqbdh_user_defined",
                    "textures/misc/oil_enchanted_glint_item_true.png");
        }

        return create(
                name,
                DefaultVertexFormat.POSITION_TEX,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_GLINT_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, true, false))
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setDepthTestState(EQUAL_DEPTH_TEST)
                        .setTransparencyState(GLINT_TRANSPARENCY)
                        .setTexturingState(GLINT_TEXTURING)  // ★ 滚动效果
                //        .setLayeringState(VIEW_OFFSET_Z_LAYERING)  // ★ 解决 Z-Fighting
                        .createCompositeState(false)
        );
    }

    /**
     * 直接油光（GUI）
     */
    private static RenderType createDirectGlintType(String name, ResourceLocation texture) {
        if (texture == null) {
            texture = new ResourceLocation("hqbdh_user_defined",
                    "textures/misc/oil_enchanted_glint_item_true.png");
        }

        return create(
                name,
                DefaultVertexFormat.POSITION_TEX,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_GLINT_DIRECT_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, true, false))
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setDepthTestState(EQUAL_DEPTH_TEST)
                        .setTransparencyState(GLINT_TRANSPARENCY)
                        .setTexturingState(GLINT_TEXTURING)  // ★ 滚动效果
    //                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)  // ★ 解决 Z-Fighting
                        .createCompositeState(false)
        );
    }

    /**
     * ★★★ 实体油光（方块实体渲染）- 烤架场景核心 ★★★
     *
     * 关键配置：
     * - RENDERTYPE_ENTITY_GLINT_SHADER：实体附魔着色器
     * - ENTITY_GLINT_TEXTURING：让 128x128 纹理产生滚动效果，像原版附魔一样
     * - EQUAL_DEPTH_TEST：像素级对齐，油光只出现在物品有像素的地方
     * - VIEW_OFFSET_Z_LAYERING：原版解决 Z-Fighting 的方案
     */
    private static RenderType createEntityGlintType(String name, ResourceLocation texture) {
        if (texture == null) {
            texture = new ResourceLocation("hqbdh_user_defined",
                    "textures/misc/oil_enchanted_glint_item_true.png");
        }

        return create(
                name,
                DefaultVertexFormat.POSITION_TEX,
                VertexFormat.Mode.QUADS,
                256,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_GLINT_SHADER)  // ★ 实体附魔着色器
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, true, false))
                        .setWriteMaskState(COLOR_WRITE)  // 只写颜色，不写深度
                        .setCullState(NO_CULL)
                        .setDepthTestState(EQUAL_DEPTH_TEST)  // ★ 像素级对齐
                        .setTransparencyState(GLINT_TRANSPARENCY)
                        .setTexturingState(ENTITY_GLINT_TEXTURING)  // ★ 核心：让纹理滚动起来
     //                   .setLayeringState(VIEW_OFFSET_Z_LAYERING)  // ★ 原版解决 Z-Fighting
                        .createCompositeState(false)
        );
    }

    // ==================== 清理方法 ====================

    public static void clearCache() {
        GLINT_CACHE.clear();
        DIRECT_GLINT_CACHE.clear();
        ENTITY_GLINT_CACHE.clear();
    }

    // ==================== 兼容旧代码 ====================

    public static final RenderType OIL_GLINT = getGlint(SeasoningType.OIL);
    public static final RenderType RED_OIL_GLINT = getGlint(SeasoningType.RED_OIL);
    public static final RenderType SOY_SAUCE_GLINT = getGlint(SeasoningType.SOY_SAUCE);
}