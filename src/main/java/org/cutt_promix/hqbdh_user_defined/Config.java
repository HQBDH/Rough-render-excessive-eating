package org.cutt_promix.hqbdh_user_defined;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    // 后续可添加配置项
    // 例如：熔炼速度倍率、所需铁锭数量等

    static final ForgeConfigSpec SPEC = BUILDER.build();
}
