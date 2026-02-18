package org.cutt_promix.hqbdh_user_defined.client.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.cutt_promix.hqbdh_user_defined.Hqbdh_user_defined;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Hqbdh_user_defined.MODID);

    public static final RegistryObject<SimpleParticleType> HOT_POT_STEAM =
            PARTICLE_TYPES.register("hot_pot_steam", () -> new SimpleParticleType(false));

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}