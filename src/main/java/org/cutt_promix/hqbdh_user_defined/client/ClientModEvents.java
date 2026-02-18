package org.cutt_promix.hqbdh_user_defined.client;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;
import org.cutt_promix.hqbdh_user_defined.blockentity.ModBlockEntities;
import org.cutt_promix.hqbdh_user_defined.client.particle.HotPotSteamParticle;
import org.cutt_promix.hqbdh_user_defined.client.particle.ModParticles;
/**
 * 客户端模组事件处理
 * 用于注册额外的模型等
 */
@Mod.EventBusSubscriber(modid = Hqbdh_user_defined.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    /**
     * 注册额外的模型
     * 这样bbq_stick_base模型才能被加载
     */
    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        // 注册bbq_stick_base模型
        event.register(new ResourceLocation(Hqbdh_user_defined.MODID, "item/bbq_stick_base"));

        // 也注册block模型作为备用
        event.register(new ResourceLocation(Hqbdh_user_defined.MODID, "block/bbq_stick"));
        //     BlockEntityRenderers.register(ModBlockEntities.HOT_POT.get(), HotPotRenderer::new);
    }
    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.HOT_POT_STEAM.get(), HotPotSteamParticle.Provider::new);
    }
}
