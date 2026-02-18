package org.cutt_promix.hqbdh_user_defined.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Hqbdh_user_defined.MODID);

    public static final RegistryObject<CreativeModeTab> HQBDH_TAB = CREATIVE_MODE_TABS.register("hqbdh_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.SMELTING_STATION.get()))
                    .title(Component.translatable("itemGroup.hqbdh_user_defined"))
                    .displayItems((parameters, output) -> {
                        // 添加所有自定义物品
                        output.accept(ModItems.SMELTING_STATION.get());
                        output.accept(ModItems.BBQ_STICK.get());
                        output.accept(ModItems.KAOJIA_zong.get());
                        output.accept(ModItems.AUTHOR_STICK.get());
                        output.accept(ModItems.AN_SHAN_WORK_BLOCK.get());

                        // 调料
                        output.accept(ModItems.OIL_GLASS_BOTTLE.get());
                        output.accept(ModItems.RED_OIL_GLASS_BOTTLE.get());
                        output.accept(ModItems.SUN_GLASS_BOTTLE.get());
                        output.accept(ModItems.SOY_SAUCE_GLASS_BOTTLE.get());
                        output.accept(ModItems.CHILI_POWDER_GLASS_BOTTLE.get());
                        // ===== 火锅方块（含流体的） =====
                        output.accept(ModItems.HOT_POT_TRUE.get());           // 空铁锅
                        output.accept(ModItems.TOMATO_HOT_POT.get());         // 番茄火锅
                        output.accept(ModItems.PLAIN_HOT_POT.get());          // 清汤火锅
                        output.accept(ModItems.MILK_HOT_POT.get());           // 牛奶火锅
                        output.accept(ModItems.SPICY_HOT_POT.get());          // 麻辣火锅
                        output.accept(ModItems.MIXPLAIN_SPICY_HOT_POT.get()); // 鸳鸯火锅
                        output.accept(ModItems.STRAWBERRY_MARSHMALLOW_POT.get()); // 草莓棉花糖锅

                        // ===== 特殊方块 =====
                        output.accept(ModItems.SOUL_BLOCK.get());                    // 灵魂方块
                        output.accept(ModItems.STRAWBERRY_MARSHMALLOW_BLOCK.get()); // 草莓棉花糖方块
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
