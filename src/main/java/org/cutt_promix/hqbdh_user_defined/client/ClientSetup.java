package org.cutt_promix.hqbdh_user_defined.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.cutt_promix.hqbdh_user_defined.client.renderer.BbqStickBlockRenderer;
import org.cutt_promix.hqbdh_user_defined.client.renderer.ThrownOilBottleRenderer;
import org.cutt_promix.hqbdh_user_defined.client.renderer.layer.OilGlintRenderLayer;
import org.cutt_promix.hqbdh_user_defined.entity.ModEntityTypes;
import org.cutt_promix.hqbdh_user_defined.item.AuthorStickItem;
import org.cutt_promix.hqbdh_user_defined.mixin.LivingEntityRendererAccessor;
import org.cutt_promix.hqbdh_user_defined.network.ModNetworking;
import org.cutt_promix.hqbdh_user_defined.network.ToggleSelectionModePacket;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;
import org.cutt_promix.hqbdh_user_defined.client.renderer.HotPotRenderer;
import org.cutt_promix.hqbdh_user_defined.client.renderer.HotPotTrueBlockEntityRenderer;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;

@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // 注册水下效果事件监听器
       // MinecraftForge.EVENT_BUS.register(HotPotFluidOverlay.class);
        // 客户端初始化逻辑
        event.enqueueWork(() -> {
            // 客户端线程安全的初始化代码
            Hqbdh_user_defined.LOGGER.info("Hot Pot underwater overlay system initialized");
        });
    }

    private static ItemStack lastHeldItem = ItemStack.EMPTY;

    /**
     * MOD事件总线上的事件
     */
    @Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {

        @SubscribeEvent
        public static void registerKeyBindings(RegisterKeyMappingsEvent event) {
            event.register(ModKeyBindings.SELECTION_MODE_KEY);
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(
                    ModBlockEntities.BBQ_STICK_BLOCK.get(),
                    BbqStickBlockRenderer::new
            );
            event.registerEntityRenderer(
                    ModEntityTypes.THROWN_OIL_BOTTLE.get(),
                    ThrownOilBottleRenderer::new
            );
            event.registerBlockEntityRenderer(ModBlockEntities.HOT_POT_TRUE.get(), HotPotTrueBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.HOT_POT.get(), HotPotRenderer::new);
        }

        /**
         * 添加渲染层事件 - 最优版本
         * 综合了事件API的安全性 + Mixin的重复检查 + 全实体遍历的兼容性
         */
        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            // 1. 为玩家添加油光渲染层
            addLayerToPlayers(event);

            // 2. 为所有生物添加油光渲染层（包括其他模组）
            addLayerToAllLivingEntities(event);
        }

        /**
         * 为玩家添加油光渲染层
         */
        private static void addLayerToPlayers(EntityRenderersEvent.AddLayers event) {
            for (String skinName : event.getSkins()) {
                PlayerRenderer playerRenderer = event.getSkin(skinName);
                if (playerRenderer != null) {
                    // 玩家渲染器也检查重复
                    if (!hasOilLayer(playerRenderer)) {
                        playerRenderer.addLayer(new OilGlintRenderLayer<>(playerRenderer));
                    }
                }
            }
        }

        /**
         * 为所有生物实体添加油光渲染层
         *
         * 策略：
         * 1. 遍历所有注册的实体类型（支持所有mod）
         * 2. 使用事件API获取渲染器（保证初始化时机）
         * 3. 使用Mixin检查重复（防止多次添加）
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void addLayerToAllLivingEntities(EntityRenderersEvent.AddLayers event) {
            int addedCount = 0;
            int skippedCount = 0;

            for (EntityType<?> entityType : ForgeRegistries.ENTITY_TYPES) {
                try {
                    // ========== 方式1：优先使用事件API（推荐） ==========
                    LivingEntityRenderer<?, ?> renderer = tryGetRendererFromEvent(event, entityType);

                    // ========== 方式2：如果事件API失败，回退到直接获取 ==========
                    if (renderer == null) {
                        renderer = tryGetRendererFromDispatcher(entityType);
                    }

                    if (renderer != null) {
                        // ========== 使用Mixin检查是否已添加 ==========
                        if (!hasOilLayer(renderer)) {
                            renderer.addLayer(new OilGlintRenderLayer(renderer));
                            addedCount++;
                        } else {
                            skippedCount++;
                        }
                    }
                } catch (Exception e) {
                    // 非LivingEntity类型，静默跳过
                }
            }

     //       Hqbdh_user_defined.LOGGER.info(//日志调试输出用的
       //             "Oil render layer: added to {} entities, skipped {} (already had layer)",
         //           addedCount, skippedCount);
        }

        /**
         * 尝试通过事件API获取渲染器
         */
        @SuppressWarnings("unchecked")
        private static LivingEntityRenderer<?, ?> tryGetRendererFromEvent(
                EntityRenderersEvent.AddLayers event, EntityType<?> entityType) {
            try {
                // 这里需要强转，但用try-catch保护
                EntityType<? extends LivingEntity> livingType =
                        (EntityType<? extends LivingEntity>) entityType;
                return event.getRenderer(livingType);
            } catch (ClassCastException | IllegalArgumentException e) {
                return null;
            }
        }

        /**
         * 回退方案：从渲染调度器直接获取
         * 用于处理事件API无法获取的情况
         */
        private static LivingEntityRenderer<?, ?> tryGetRendererFromDispatcher(EntityType<?> entityType) {
            try {
                EntityRenderer<?> renderer = Minecraft.getInstance()
                        .getEntityRenderDispatcher()
                        .renderers
                        .get(entityType);

                if (renderer instanceof LivingEntityRenderer<?, ?> livingRenderer) {
                    return livingRenderer;
                }
            } catch (Exception e) {
                // 忽略
            }
            return null;
        }

        /**
         * 使用Mixin访问器检查是否已添加油光层
         */
        @SuppressWarnings("rawtypes")
        private static boolean hasOilLayer(LivingEntityRenderer renderer) {
            try {
                LivingEntityRendererAccessor accessor = (LivingEntityRendererAccessor) renderer;
                return accessor.hqbdh_getLayers().stream()
                        .anyMatch(layer -> layer instanceof OilGlintRenderLayer);
            } catch (Exception e) {
                // 如果Mixin失败，返回false允许添加
                return false;
            }
        }
    }

    /**
     * 监听按键输入
     */
    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        if (ModKeyBindings.SELECTION_MODE_KEY.consumeClick()) {
            ItemStack heldItem = mc.player.getMainHandItem();
            ItemStack offHandItem = mc.player.getOffhandItem();

            boolean holdingStick = heldItem.getItem() == ModItems.AUTHOR_STICK.get() ||
                    offHandItem.getItem() == ModItems.AUTHOR_STICK.get();

            if (holdingStick) {
                ModNetworking.sendToServer(new ToggleSelectionModePacket());
            } else {
                mc.player.displayClientMessage(
                        Component.literal("§c请手持作者手杖才能使用框选模式！"),
                        true
                );
            }
        }
    }


    /**
     * 监听玩家切换物品
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        ItemStack currentItem = mc.player.getMainHandItem();

        if (!ItemStack.isSameItem(lastHeldItem, currentItem)) {
            AuthorStickItem.onItemChange(mc.player, lastHeldItem, currentItem);
            lastHeldItem = currentItem.copy();
        }
    }
}
