package org.cutt_promix.hqbdh_user_defined.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

/**
 * 调味料类型枚举。
 *
 * 纹理模式说明：
 * - DYNAMIC：动态油光模式，UV 随时间滚动，产生流动光泽效果
 * - DYNAMIC_INVERSE：反向动态油光，环境越暗越亮（铀辐射光效）
 * - STATIC：静态粉末模式，UV 固定不动，纹理贴在模型表面不移动
 * - NONE_MODE：无纹理叠加
 */
public enum SeasoningType {
    NONE("none", null, null, GlintMode.NONE_MODE),

    // ==================== 动态油光类 ====================
    OIL("oil", "HasOil",
            "textures/misc/oil_enchanted_glint_item_true_5.png",
            GlintMode.DYNAMIC),
    RED_OIL("red_oil", "HasRedOil",
            "textures/misc/red_oil_enchanted_glint_item_true.png",
            GlintMode.DYNAMIC),
    SOY_SAUCE("soy_sauce", "HasSoySauce",
            "textures/misc/soy_sauce_enchanted_glint_item.png",
            GlintMode.DYNAMIC),

    // ==================== 静态粉末类 ====================
    CUMIN("cumin", "HasCumin",
            "textures/misc/cumin_powder_overlay.png",
            GlintMode.STATIC),
    CHILI_POWDER("chili_powder", "HasChiliPowder",
            "textures/misc/chili_powder_overlay.png",
            GlintMode.STATIC),

    // ==================== 反向动态油光类（Alex's Caves 联动）====================
    URANIUM("uranium", "HasUranium",
            "textures/misc/uranium_glint_overlay_dark.png",
            GlintMode.DYNAMIC_INVERSE),
    URANIUM_SHARD("uranium_shard", "HasUraniumShard",
            "textures/misc/uranium_glint_overlay_dark.png",
            GlintMode.DYNAMIC_INVERSE);

    // ==================== 纹理模式枚举 ====================
    public enum GlintMode {
        /** 无纹理叠加 */
        NONE_MODE,
        /** 动态油光：UV 随时间滚动 */
        DYNAMIC,
        /** 反向动态油光：UV 随时间滚动，环境越暗越亮 */
        DYNAMIC_INVERSE,
        /** 静态粉末：UV 固定，纹理贴在表面不动 */
        STATIC
    }

    // ==================== 字段 ====================
    private final String name;
    private final String nbtTag;
    private final String texturePath;
    private final ResourceLocation textureLocation;
    private final GlintMode glintMode;

    SeasoningType(String name, String nbtTag, String texturePath, GlintMode glintMode) {
        this.name = name;
        this.nbtTag = nbtTag;
        this.texturePath = texturePath;
        this.textureLocation = texturePath != null ?
                new ResourceLocation(Hqbdh_user_defined.MODID, texturePath) : null;
        this.glintMode = glintMode;
    }

    // ==================== 访问器 ====================
    public String getName() { return name; }
    public String getNbtTag() { return nbtTag; }
    public ResourceLocation getTextureLocation() { return textureLocation; }
    public GlintMode getGlintMode() { return glintMode; }

    /**
     * 是否有纹理叠加效果（动态、反向动态或静态均算有）。
     */
    public boolean hasGlint() {
        return glintMode != GlintMode.NONE_MODE && textureLocation != null;
    }

    /**
     * 是否为动态油光模式（包含正向和反向）。
     */
    public boolean isDynamic() {
        return glintMode == GlintMode.DYNAMIC || glintMode == GlintMode.DYNAMIC_INVERSE;
    }

    /**
     * 是否为反向动态油光模式。
     */
    public boolean isDynamicInverse() {
        return glintMode == GlintMode.DYNAMIC_INVERSE;
    }

    /**
     * 是否为静态粉末模式。
     */
    public boolean isStatic() {
        return glintMode == GlintMode.STATIC;
    }

    /**
     * 是否需要 Alex's Caves 模组才可用。
     */
    public boolean requiresAlexsCaves() {
        return this == URANIUM || this == URANIUM_SHARD;
    }

    // ==================== 物品映射 ====================
    /**
     * Alex's Caves 物品缓存（延迟初始化，避免模组未加载时崩溃）
     */
    private static Item cachedUranium = null;
    private static Item cachedUraniumShard = null;
    private static boolean alexsCavesItemsResolved = false;

    private static void resolveAlexsCavesItems() {
        if (alexsCavesItemsResolved) return;
        alexsCavesItemsResolved = true;

        if (!ModList.get().isLoaded("alexscaves")) return;

        try {
            cachedUranium = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("alexscaves", "uranium"));
            cachedUraniumShard = ForgeRegistries.ITEMS.getValue(
                    new ResourceLocation("alexscaves", "uranium_shard"));
        } catch (Exception e) {
            // 安全忽略，物品不存在
            cachedUranium = null;
            cachedUraniumShard = null;
        }
    }

    public static SeasoningType fromItem(Item item) {
        if (item == ModItems.OIL_GLASS_BOTTLE.get()) return OIL;
        if (item == ModItems.RED_OIL_GLASS_BOTTLE.get()) return RED_OIL;
        if (item == ModItems.SUN_GLASS_BOTTLE.get()) return CUMIN;
        if (item == ModItems.SOY_SAUCE_GLASS_BOTTLE.get()) return SOY_SAUCE;
        if (item == ModItems.CHILI_POWDER_GLASS_BOTTLE.get()) return CHILI_POWDER;

        // Alex's Caves 联动物品
        resolveAlexsCavesItems();
        if (cachedUranium != null && item == cachedUranium) return URANIUM;
        if (cachedUraniumShard != null && item == cachedUraniumShard) return URANIUM_SHARD;

        return NONE;
    }

    public static boolean isSeasoning(Item item) {
        return fromItem(item) != NONE;
    }
}