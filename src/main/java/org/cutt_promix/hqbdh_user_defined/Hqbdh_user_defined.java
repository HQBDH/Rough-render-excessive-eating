package org.cutt_promix.hqbdh_user_defined;

import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.resource.PathPackResources;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.cutt_promix.hqbdh_user_defined.client.renderer.KaojiaRenderer;
import org.cutt_promix.hqbdh_user_defined.client.renderer.LongAnShanWorkRenderer;
import org.cutt_promix.hqbdh_user_defined.client.renderer.SmeltingStationRenderer;
import org.cutt_promix.hqbdh_user_defined.client.renderer.HotPotRenderer;
import org.cutt_promix.hqbdh_user_defined.client.screen.ModConfigScreen;
import org.cutt_promix.hqbdh_user_defined.config.ModConfigHandler;
import org.cutt_promix.hqbdh_user_defined.effect.ModMobEffects;
import org.cutt_promix.hqbdh_user_defined.entity.ModEntityTypes;
import org.cutt_promix.hqbdh_user_defined.network.ModNetworking;
import org.cutt_promix.hqbdh_user_defined.registry.ModBlocks;
import org.cutt_promix.hqbdh_user_defined.registry.ModCreativeTabs;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.cutt_promix.hqbdh_user_defined.registry.ModSounds;
import org.cutt_promix.hqbdh_user_defined.sound.FoodSoundManager;
import org.cutt_promix.hqbdh_user_defined.client.particle.ModParticles;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;

@Mod(Hqbdh_user_defined.MODID)
public class Hqbdh_user_defined {
    public static final String MODID = "hqbdh_user_defined";
    public static final Logger LOGGER = LogUtils.getLogger();

    // 特殊NBT键名，用于组合食物系统
    public static final String FOOD_EFFECT_NBT_KEY = "HqbdhFoodEffect";
    public static final String SMELTING_STATION_EFFECT = "smelting_station_helmet";

    public Hqbdh_user_defined() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // 注册配置
        ModConfigHandler.register();

        // 注册配置屏幕
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (mc, parentScreen) -> new ModConfigScreen(parentScreen)
                )
        );

        // 注册方块、物品和方块实体
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);

        // 【统一】注册声音（ModSounds 会自动从内置 sounds.json 注册所有食物声音）
        ModSounds.register(modEventBus);

        ModCreativeTabs.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModEntityTypes.register(modEventBus);
        ModParticles.register(modEventBus);

        // 监听资源包加载事件（用于外部食物音乐）
        modEventBus.addListener(this::onAddPackFinders);
        modEventBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.register(this);
    }

    /**
     * 注册外部食物音乐资源包
     * 将游戏目录下的 food_music 文件夹作为资源包加载
     *
     * 【重要】这个外部资源包的优先级高于模组内置资源
     * 所以外部的 ogg 文件会覆盖内置同名声音
     */
    private void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.CLIENT_RESOURCES) {
            // 先初始化文件夹结构
            FoodSoundManager.initDirectories();

            Path packPath = FoodSoundManager.getResourcePackRoot();
            if (packPath != null && Files.exists(packPath)) {
                event.addRepositorySource(consumer -> {
                    try {
                        Pack pack = Pack.readMetaAndCreate(
                                "food_music_pack",
                                Component.literal("食物音乐资源包（外部自定义）"),
                                true,  // 默认启用
                                (id) -> new PathPackResources(id, true, packPath),
                                PackType.CLIENT_RESOURCES,
                                Pack.Position.TOP,  // 最高优先级，覆盖内置
                                PackSource.BUILT_IN
                        );
                        if (pack != null) {
                            consumer.accept(pack);
                            LOGGER.info("[HQBDH] 已注册外部食物音乐资源包: {}", packPath);
                        }
                    } catch (Exception e) {
                        LOGGER.error("[HQBDH] 注册食物音乐资源包失败", e);
                    }
                });
            } else {
                LOGGER.warn("[HQBDH] 食物音乐资源包路径不存在: {}", packPath);
            }
        }
    }

    // 客户端事件
    @EventBusSubscriber(modid = MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                BlockEntityRenderers.register(ModBlockEntities.SMELTING_STATION.get(), SmeltingStationRenderer::new);
                BlockEntityRenderers.register(ModBlockEntities.KAOJIA_ZONG.get(), KaojiaRenderer::new);
                BlockEntityRenderers.register(ModBlockEntities.LONG_AN_SHAN_WORK.get(), LongAnShanWorkRenderer::new);
                BlockEntityRenderers.register(ModBlockEntities.HOT_POT.get(), HotPotRenderer::new);
            });
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetworking.register();
            FoodSoundManager.init();
        });
    }
}