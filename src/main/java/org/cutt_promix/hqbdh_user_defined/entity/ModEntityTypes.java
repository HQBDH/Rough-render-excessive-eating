package org.cutt_promix.hqbdh_user_defined.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;

public class ModEntityTypes {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Hqbdh_user_defined.MODID);

    // 投掷油瓶实体
    public static final RegistryObject<EntityType<ThrownOilBottleEntity>> THROWN_OIL_BOTTLE =
            ENTITY_TYPES.register("thrown_oil_bottle",
                    () -> EntityType.Builder.<ThrownOilBottleEntity>of(ThrownOilBottleEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build(new ResourceLocation(Hqbdh_user_defined.MODID, "thrown_oil_bottle").toString()));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
