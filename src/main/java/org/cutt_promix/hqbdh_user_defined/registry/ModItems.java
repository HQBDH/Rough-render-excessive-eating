package org.cutt_promix.hqbdh_user_defined.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.item.*;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Hqbdh_user_defined.MODID);

    public static final RegistryObject<Item> SMELTING_STATION = ITEMS.register("smelting_station",
            () -> new SmeltingStationItem(ModBlocks.SMELTING_STATION.get(), new Item.Properties()));

    // Kaojia方块物品
    public static final RegistryObject<Item> KAOJIA_zong = ITEMS.register("kaojia_zong",
            () -> new BlockItem(ModBlocks.KAOJIA_ZONG.get(), new Item.Properties()));

    // 作者手杖 - 既是工具又是可放置方块
    public static final RegistryObject<Item> AUTHOR_STICK = ITEMS.register("author_stick",
            () -> new AuthorStickItem(ModBlocks.AUTHOR_STICK.get(), new Item.Properties().stacksTo(1)));
    // ===== 新增：烧烤签物品 =====
    public static final RegistryObject<Item> BBQ_STICK = ITEMS.register("bbq_stick",
            () -> new BbqStickItem(new Item.Properties()));

    // ===== 新增：案山工作台方块物品 =====
    public static final RegistryObject<Item> AN_SHAN_WORK_BLOCK = ITEMS.register("an_shan_work_block",
            () -> new BlockItem(ModBlocks.AN_SHAN_WORK_BLOCK.get(), new Item.Properties()));
    /** 油瓶 */
    public static final RegistryObject<Item> OIL_GLASS_BOTTLE = ITEMS.register("oil_glass_bottle",
            () -> new OilGlassBottleItem(new Item.Properties().stacksTo(16)));
//注册特殊化处理的类，否则就是常规的物品类
    /** 红油瓶 */
    public static final RegistryObject<Item> RED_OIL_GLASS_BOTTLE = ITEMS.register("red_oil_glass_bottle",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** 太阳瓶 */
    public static final RegistryObject<Item> SUN_GLASS_BOTTLE = ITEMS.register("sun_glass_bottle",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** 酱油瓶 */
    public static final RegistryObject<Item> SOY_SAUCE_GLASS_BOTTLE = ITEMS.register("soy_sauce_glass_bottle",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** 辣椒粉瓶 */
    public static final RegistryObject<Item> CHILI_POWDER_GLASS_BOTTLE = ITEMS.register("chili_powder_glass_bottle",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TOMATO_HOT_POT = ITEMS.register("tomato_hot_pot",
            () -> new BlockItem(ModBlocks.TOMATO_HOT_POT.get(), new Item.Properties()));

    public static final RegistryObject<Item> STRAWBERRY_MARSHMALLOW_POT = ITEMS.register("strawberry_marshmallow_pot",
            () -> new BlockItem(ModBlocks.STRAWBERRY_MARSHMALLOW_POT.get(), new Item.Properties()));

    // 新增
    public static final RegistryObject<Item> SOUL_BLOCK = ITEMS.register("soul_block",
            () -> new BlockItem(ModBlocks.SOUL_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> STRAWBERRY_MARSHMALLOW_BLOCK = ITEMS.register("strawberry_marshmallow_block",
            () -> new BlockItem(ModBlocks.STRAWBERRY_MARSHMALLOW_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<Item> HOT_POT_TRUE = ITEMS.register("hot_pot_true",
            () -> new BlockItem(ModBlocks.HOT_POT_TRUE.get(), new Item.Properties()));

    public static final RegistryObject<Item> PLAIN_HOT_POT = ITEMS.register("plain_hot_pot",
            () -> new BlockItem(ModBlocks.PLAIN_HOT_POT.get(), new Item.Properties()));

    public static final RegistryObject<Item> MILK_HOT_POT = ITEMS.register("milk_hot_pot",
            () -> new BlockItem(ModBlocks.MILK_HOT_POT.get(), new Item.Properties()));

    public static final RegistryObject<Item> MIXPLAIN_SPICY_HOT_POT = ITEMS.register("mixplain_spicy_hot_pot",
            () -> new BlockItem(ModBlocks.MIXPLAIN_SPICY_HOT_POT.get(), new Item.Properties()));

    public static final RegistryObject<Item> SPICY_HOT_POT = ITEMS.register("spicy_hot_pot",
            () -> new BlockItem(ModBlocks.SPICY_HOT_POT.get(), new Item.Properties()));
    // 饺子物品 - 可放置、可食用（熟的才能吃）
    // 饺子物品 - 纯物品，不是BlockItem
    public static final RegistryObject<Item> JIAOZI = ITEMS.register("jiaozi",
            () -> new JiaoziItem(new Item.Properties().stacksTo(16)));

}
