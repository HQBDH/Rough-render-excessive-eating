package org.cutt_promix.hqbdh_user_defined.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/**
 * 模组配置
 * 控制食物音乐系统
 */
public class ModConfigHandler {

    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    // 食物音乐配置
    public static final ForgeConfigSpec.BooleanValue FOOD_MUSIC_ENABLED;
    public static final ForgeConfigSpec.DoubleValue FOOD_MUSIC_VOLUME;
    public static final ForgeConfigSpec.BooleanValue FOOD_MUSIC_SHOW_MESSAGE;

    static {
        BUILDER.comment("食物音乐系统配置").push("food_music");

        FOOD_MUSIC_ENABLED = BUILDER
                .comment("是否启用食物音乐")
                .comment("Enable food music")
                .define("enabled", true);

        FOOD_MUSIC_VOLUME = BUILDER
                .comment("食物音乐音量 (0.0 - 2.0)")
                .comment("Food music volume")
                .defineInRange("volume", 1.0, 0.0, 2.0);

        FOOD_MUSIC_SHOW_MESSAGE = BUILDER
                .comment("是否在播放音乐时显示消息")
                .comment("Show message when playing food music")
                .define("showMessage", true);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, "hqbdh_user_defined-client.toml");
    }

    // ==================== 便捷访问方法 ====================

    public static boolean isFoodMusicEnabled() {
        return FOOD_MUSIC_ENABLED.get();
    }

    public static float getFoodMusicVolume() {
        return FOOD_MUSIC_VOLUME.get().floatValue();
    }

    public static boolean shouldShowMessage() {
        return FOOD_MUSIC_SHOW_MESSAGE.get();
    }
}
