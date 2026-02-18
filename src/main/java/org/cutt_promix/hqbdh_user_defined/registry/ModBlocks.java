package org.cutt_promix.hqbdh_user_defined.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.block.*;
import org.cutt_promix.hqbdh_user_defined.block.BbqStickBlock;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, Hqbdh_user_defined.MODID);

    public static final RegistryObject<Block> SMELTING_STATION = BLOCKS.register("smelting_station",
            () -> new SmeltingStationBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 15)));

    // Kaojia烤架方块
    public static final RegistryObject<Block> KAOJIA_ZONG = BLOCKS.register("kaojia_zong",
            () -> new KaojiaZongBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));
    // 作者手杖方块
    public static final RegistryObject<Block> AUTHOR_STICK = BLOCKS.register("author_stick",
            () -> new AuthorStickBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(1.0F)
                    .noOcclusion()));
    // ===== 新增：案山工作台 =====
    public static final RegistryObject<Block> AN_SHAN_WORK_BLOCK = BLOCKS.register("an_shan_work_block",
            () -> new AnShanWorkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .noOcclusion()));

    // ===== 新增：带签的案山工作台 =====
    public static final RegistryObject<Block> LONG_AN_SHAN_WORK_BLOCK = BLOCKS.register("long_an_shan_work_block",
            () -> new LongAnShanWorkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .noOcclusion()));
    // BBQ签子方块（可放置）
    public static final RegistryObject<Block> BBQ_STICK_BLOCK = BLOCKS.register("bbq_stick_block",
            () -> new BbqStickBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    // 番茄火锅
    public static final RegistryObject<Block> TOMATO_HOT_POT = BLOCKS.register("tomato_hot_pot",
            () -> new TomatoHotPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.0F)
                    .noOcclusion()));

    public static final RegistryObject<Block> STRAWBERRY_MARSHMALLOW_POT = BLOCKS.register("strawberry_marshmallow_pot",
            () -> new StrawberryMarshmallowpotBlock(BlockBehaviour.Properties.of()  // ✅ 修复
                    .mapColor(MapColor.COLOR_PINK)
                    .strength(2.0F)
                    .noOcclusion()));

    // 新增：灵魂方块（soul_block）
    public static final RegistryObject<Block> SOUL_BLOCK = BLOCKS.register("soul_block",
            () -> new SoulBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(2.0F)
                    .noOcclusion()));

    // 新增：草莓棉花糖方块（非锅）
    public static final RegistryObject<Block> STRAWBERRY_MARSHMALLOW_BLOCK = BLOCKS.register("strawberry_marshmallow_block",
            () -> new StrawberryMarshmallowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PINK)
                    .strength(1.5F)
                    .noOcclusion()));

    // 新增：基础火锅方块
    public static final RegistryObject<Block> HOT_POT_TRUE = BLOCKS.register("hot_pot_true",
            () -> new HotPotTrueBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0F)
                    .noOcclusion()));

    // 清汤火锅
    public static final RegistryObject<Block> PLAIN_HOT_POT = BLOCKS.register("plain_hot_pot",
            () -> new PlainHotPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(2.0F)
                    .noOcclusion()));

    // 牛奶火锅
    public static final RegistryObject<Block> MILK_HOT_POT = BLOCKS.register("milk_hot_pot",
            () -> new MilkHotPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(2.0F)
                    .noOcclusion()));

    // 鸳鸯火锅
    public static final RegistryObject<Block> MIXPLAIN_SPICY_HOT_POT = BLOCKS.register("mixplain_spicy_hot_pot",
            () -> new MixPlainSpicyHotPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0F)
                    .noOcclusion()));

    // 麻辣火锅
    public static final RegistryObject<Block> SPICY_HOT_POT = BLOCKS.register("spicy_hot_pot",
            () -> new SpicyHotPotBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_RED)
                    .strength(2.0F)
                    .noOcclusion()));


}
