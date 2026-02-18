package org.cutt_promix.hqbdh_user_defined.blockentity;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Hqbdh_user_defined.MODID);

    public static final RegistryObject<BlockEntityType<SmeltingStationBlockEntity>> SMELTING_STATION =
            BLOCK_ENTITIES.register("smelting_station",
                    () -> BlockEntityType.Builder.of(SmeltingStationBlockEntity::new,
                            ModBlocks.SMELTING_STATION.get()).build(null));

    public static final RegistryObject<BlockEntityType<KaojiaBlockEntity>> KAOJIA_ZONG =
            BLOCK_ENTITIES.register("kaojia_zong",
                    () -> BlockEntityType.Builder.of(KaojiaBlockEntity::new,
                            ModBlocks.KAOJIA_ZONG.get()).build(null));
    // 带烧烤签的案山工作台方块实体
    public static final RegistryObject<BlockEntityType<LongAnShanWorkBlockEntity>> LONG_AN_SHAN_WORK =
            BLOCK_ENTITIES.register("long_an_shan_work",
                    () -> BlockEntityType.Builder.of(LongAnShanWorkBlockEntity::new,
                            ModBlocks.LONG_AN_SHAN_WORK_BLOCK.get()).build(null));
    // BBQ签子方块实体
    public static final RegistryObject<BlockEntityType<BbqStickBlockEntity>> BBQ_STICK_BLOCK =
            BLOCK_ENTITIES.register("bbq_stick_block",
                    () -> BlockEntityType.Builder.of(BbqStickBlockEntity::new,
                            ModBlocks.BBQ_STICK_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<HotPotBlockEntity>> HOT_POT =
            BLOCK_ENTITIES.register("hot_pot", () ->
                    BlockEntityType.Builder.of(HotPotBlockEntity::new,

                            ModBlocks.TOMATO_HOT_POT.get(),
                            ModBlocks.STRAWBERRY_MARSHMALLOW_POT.get(),  // ✅ 更新引用
                            ModBlocks.PLAIN_HOT_POT.get(),
                            ModBlocks.MILK_HOT_POT.get(),
                            ModBlocks.MIXPLAIN_SPICY_HOT_POT.get(),
                            ModBlocks.SPICY_HOT_POT.get()
                    ).build(null));
    public static final RegistryObject<BlockEntityType<HotPotTrueBlockEntity>> HOT_POT_TRUE =
            BLOCK_ENTITIES.register("hot_pot_true",
                    () -> BlockEntityType.Builder.of(
                            HotPotTrueBlockEntity::new,
                            ModBlocks.HOT_POT_TRUE.get()
                    ).build(null));


    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
