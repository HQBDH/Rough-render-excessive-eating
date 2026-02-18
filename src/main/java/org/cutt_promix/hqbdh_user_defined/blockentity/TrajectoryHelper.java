package org.cutt_promix.hqbdh_user_defined.blockentity;

/**
 * 轨迹计算辅助类 - 统一定义所有层级的物品运动轨迹
 *
 * 坐标系：方块内部坐标，(0,0,0)为方块西北下角，(1,1,1)为方块东南上角
 *
 * ====== 坐标约定 ======
 *
 * 上行侧（Stack1）水平位置：NW角 (EDGE_NW=0.3, EDGE_NW=0.3)
 * 下行侧（Stack2）水平位置：SE角 (EDGE_SE=0.7, EDGE_SE=0.7)
 * 中心水平位置：(CENTER=0.5, CENTER=0.5)
 *
 * Y轴范围：
 * - 方块底部入口/出口：Y_BOTTOM = 0.2
 * - 方块顶部入口/出口：Y_TOP = 1.2（超出方块顶面，与上方方块的0.2衔接）
 * - 水面/顶面高度：Y_SURFACE = 1.0（Stack1上升终点、Stack2下降起点）
 * - 倒V峰值Y - 保留兼容：Y_PEAK = 1.1
 * - V谷值Y - 保留兼容：Y_TROUGH = 0.2
 *
 * ====== 各层级轨迹（修改后）======
 *
 * 【MIDDLE - 中层】
 *   Stack1: 直线上升 (NW, 0.2) → (NW, 1.2)
 *   Stack2: 直线下降 (SE, 1.2) → (SE, 0.2)
 *
 * 【TOP - 顶层】
 *   Stack1: 仅上升 (NW, 0.2) → (CENTER, 1.0)，到顶后传递给Stack2
 *   Stack2: 直线下降 (SE, 1.2) → (SE, 0.2)
 *
 * 【BOTTOM - 底层】
 *   Stack1: 直线上升 (NW, 0.2) → (NW, 1.2)
 *   Stack2: 仅下降 (SE, 1.0) → (EDGE_NW, 0.2)，到底后传递给Stack1
 *
 * 【SINGLE - 单独】
 *   Stack1: 仅上升 (NW, 0.2) → (CENTER, 1.0)，到顶后传递给Stack2
 *   Stack2: 仅下降 (CENTER, 1.0) → (SE, 0.2)，到底后传递给Stack1
 */
public final class TrajectoryHelper {

    private TrajectoryHelper() {}

    // ========== 坐标常量 ==========

    /** 上行侧（Stack1）的水平位置 */
    public static final float EDGE_NW = 0.3f;

    /** 下行侧（Stack2）的水平位置 */
    public static final float EDGE_SE = 0.7f;

    /** 中心水平位置 */
    public static final float CENTER = 0.5f;

    /** Y轴底部（方块下缘偏上） */
    public static final float Y_BOTTOM = 0.2f;

    /** Y轴顶部（超出方块顶面，与上方衔接） */
    public static final float Y_TOP = 1.2f;

    /** 水面/顶面高度（Stack1上升终点、Stack2下降起点） */
    public static final float Y_SURFACE = 1.0f;

    /** 倒V峰值Y - 不再使用，保留兼容 */
    public static final float Y_PEAK = 1.1f;

    /** V谷值Y - 不再使用，保留兼容 */
    public static final float Y_TROUGH = 0.2f;

    // ================================================================
    // ==================== Stack1 轨迹 ===============================
    // ================================================================

    /**
     * 获取Stack1在指定层级和进度下的位置 [x, y, z]
     *
     * 轨迹设计：
     * - MIDDLE/BOTTOM: 直线上升 (NW, 0.2) → (NW, 1.2)
     *   XZ固定在NW角，保证与上方方块衔接
     * - TOP/SINGLE: 仅上升 (NW, 0.2) → (CENTER, 1.0)
     *   XZ从NW角移到中心，到顶面后传递给Stack2
     */
    public static float[] getStack1Position(HotPotBlockEntity.LayerType type, float progress) {
        switch (type) {
            case MIDDLE:
            case BOTTOM:
                // 直线上升：(NW, Y_BOTTOM) → (NW, Y_TOP)
                // XZ固定，与上方方块的Stack1起点(NW, Y_BOTTOM)衔接
                return new float[]{
                        EDGE_NW,
                        lerp(Y_BOTTOM, Y_TOP, progress),
                        EDGE_NW
                };

            case TOP:
            case SINGLE:
                // 仅上升阶段：(NW, Y_BOTTOM) → (CENTER, Y_SURFACE)
                float et1 = easeOutQuad(progress);
                return new float[]{
                        lerp(EDGE_NW, CENTER, progress),
                        lerp(Y_BOTTOM, Y_SURFACE, et1),
                        lerp(EDGE_NW, CENTER, progress)
                };

            default:
                return new float[]{CENTER, Y_BOTTOM, CENTER};
        }
    }

    // ================================================================
    // ==================== Stack2 轨迹 ===============================
    // ================================================================

    /**
     * 获取Stack2在指定层级和进度下的位置 [x, y, z]
     *
     * 轨迹设计：
     * - MIDDLE/TOP: 直线下降 (SE, 1.2) → (SE, 0.2)
     *   XZ固定在SE角，保证与下方方块衔接
     * - BOTTOM: 仅下降 (SE, Y_SURFACE) → (EDGE_NW, Y_BOTTOM)
     *   起点XZ=SE（与中层终点XZ匹配），终点XZ=NW（传给Stack1）
     * - SINGLE: 仅下降 (CENTER, Y_SURFACE) → (SE, Y_BOTTOM)
     *   起点XZ=CENTER（与自身Stack1终点XZ匹配），终点XZ=SE
     */
    public static float[] getStack2Position(HotPotBlockEntity.LayerType type, float progress) {
        switch (type) {
            case MIDDLE:
            case TOP:
                // 直线下降：(SE, Y_TOP) → (SE, Y_BOTTOM)
                return new float[]{
                        EDGE_SE,
                        lerp(Y_TOP, Y_BOTTOM, progress),
                        EDGE_SE
                };

            case BOTTOM:
                // 底层下降：(SE, Y_SURFACE) → (EDGE_NW, Y_BOTTOM)
                // 起点XZ=SE 与中层/顶层Stack2终点(SE, 0.2)的XZ一致
                // 注意：progress=0时Y从Y_SURFACE而非Y_TOP开始，
                // 因为中层传递过来时progress重置为0
            {
                float et2 = easeInQuad(progress);
                return new float[]{
                        lerp(EDGE_SE, EDGE_NW, progress),
                        lerp(Y_SURFACE, Y_BOTTOM, et2),
                        lerp(EDGE_SE, EDGE_NW, progress)
                };
            }

            case SINGLE:
                // 单层下降：(CENTER, Y_SURFACE) → (EDGE_SE, Y_BOTTOM)
                // 起点XZ=CENTER 与自身Stack1终点(CENTER, 1.0)的XZ一致
            {
                float et2 = easeInQuad(progress);
                return new float[]{
                        lerp(CENTER, EDGE_SE, progress),
                        lerp(Y_SURFACE, Y_BOTTOM, et2),
                        lerp(CENTER, EDGE_SE, progress)
                };
            }

            default:
                return new float[]{CENTER, Y_SURFACE, CENTER};
        }
    }

    // ================================================================
    // ==================== 反向求解 progress ==========================
    // ================================================================

    /**
     * 根据位置反向求解Stack1在新层级下应有的progress
     */
    public static float reverseStack1Progress(HotPotBlockEntity.LayerType type, float[] pos) {
        float y = pos[1];
        switch (type) {
            case MIDDLE:
            case BOTTOM:
                return clamp01((y - Y_BOTTOM) / (Y_TOP - Y_BOTTOM));

            case TOP:
            case SINGLE:
                // 仅上升：y = Y_BOTTOM + easeOut(progress) * (Y_SURFACE - Y_BOTTOM)
                float rangeY = Y_SURFACE - Y_BOTTOM;
                if (rangeY < 0.001f) return 0f;
                float normalizedY1 = clamp01((y - Y_BOTTOM) / rangeY);
                // easeOutQuad反函数：et = 1-(1-t)^2 → t = 1-sqrt(1-et)
                return 1.0f - (float) Math.sqrt(Math.max(0, 1.0f - normalizedY1));

            default:
                return 0f;
        }
    }

    /**
     * 根据位置反向求解Stack2在新层级下应有的progress
     */
    public static float reverseStack2Progress(HotPotBlockEntity.LayerType type, float[] pos) {
        float y = pos[1];
        switch (type) {
            case MIDDLE:
            case TOP:
                return clamp01((Y_TOP - y) / (Y_TOP - Y_BOTTOM));

            case BOTTOM:
                // 底层下降：y = Y_SURFACE - easeIn(progress) * (Y_SURFACE - Y_BOTTOM)
            {
                float range = Y_SURFACE - Y_BOTTOM;
                if (range < 0.001f) return 0f;
                float normalizedY = clamp01((Y_SURFACE - y) / range);
                // easeInQuad反函数：et = t^2 → t = sqrt(et)
                return (float) Math.sqrt(Math.max(0, normalizedY));
            }

            case SINGLE:
                // 单层下降：y = Y_SURFACE - easeIn(progress) * (Y_SURFACE - Y_BOTTOM)
            {
                float range = Y_SURFACE - Y_BOTTOM;
                if (range < 0.001f) return 0f;
                float normalizedY = clamp01((Y_SURFACE - y) / range);
                return (float) Math.sqrt(Math.max(0, normalizedY));
            }

            default:
                return 0f;
        }
    }

    // ================================================================
    // ==================== 工具方法 ==================================
    // ================================================================

    public static float lerp(float start, float end, float t) {
        return start + (end - start) * t;
    }

    public static float easeOutQuad(float t) {
        return 1.0f - (1.0f - t) * (1.0f - t);
    }

    public static float easeInQuad(float t) {
        return t * t;
    }

    public static float clamp01(float v) {
        return Math.max(0f, Math.min(1.0f, v));
    }
}
