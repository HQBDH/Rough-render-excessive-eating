package org.cutt_promix.hqbdh_user_defined.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.cutt_promix.hqbdh_user_defined.effect.ModMobEffects;
import org.cutt_promix.hqbdh_user_defined.registry.ModItems;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 投掷油瓶实体 - 命中后在3x3范围内给予油浸效果
 */
public class ThrownOilBottleEntity extends ThrowableItemProjectile {

    private static final int EFFECT_DURATION = 600;  // 30秒
    private static final double EFFECT_RADIUS = 1.5; // 3x3范围

    // ✅ 记录已应用效果的实体，避免重复
    private final Set<Entity> affectedEntities = new HashSet<>();

    public ThrownOilBottleEntity(EntityType<? extends ThrownOilBottleEntity> type, Level level) {
        super(type, level);
    }

    public ThrownOilBottleEntity(Level level, LivingEntity shooter) {
        super(ModEntityTypes.THROWN_OIL_BOTTLE.get(), shooter, level);
    }

    public ThrownOilBottleEntity(Level level, double x, double y, double z) {
        super(ModEntityTypes.THROWN_OIL_BOTTLE.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.OIL_GLASS_BOTTLE.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);

        if (!this.level().isClientSide()) {
            double x = this.getX();
            double y = this.getY();
            double z = this.getZ();

            AABB effectArea = new AABB(
                    x - EFFECT_RADIUS, y - EFFECT_RADIUS, z - EFFECT_RADIUS,
                    x + EFFECT_RADIUS, y + EFFECT_RADIUS, z + EFFECT_RADIUS
            );

            List<LivingEntity> entities = this.level().getEntitiesOfClass(
                    LivingEntity.class, effectArea);

            for (LivingEntity entity : entities) {
                // ✅ 检查是否已经应用过效果
                if (!affectedEntities.contains(entity)) {
                    applyOilEffect(entity);
                    affectedEntities.add(entity);
                }
            }

            // 粒子效果
            this.level().broadcastEntityEvent(this, (byte) 3);
        }

        this.discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // ✅ 注意：不调用 super.onHitEntity()，避免触发额外逻辑

        Entity entity = result.getEntity();
        if (!this.level().isClientSide() && entity instanceof LivingEntity living) {
            // ✅ 检查是否已经应用过效果
            if (!affectedEntities.contains(living)) {
                applyOilEffect(living);
                affectedEntities.add(living);
            }
        }
    }

    /**
     * ✅ 统一的效果应用方法
     */
    private void applyOilEffect(LivingEntity entity) {
        entity.addEffect(new MobEffectInstance(
                ModMobEffects.OIL_SOAKED.get(),
                EFFECT_DURATION,
                0,      // amplifier
                false,  // ambient - 不是信标等环境效果
                true,   // visible - ✅ 重要：显示粒子效果
                true    // showIcon - ✅ 重要：显示状态图标
        ));
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            // 油滴粒子效果
            for (int i = 0; i < 8; i++) {
                this.level().addParticle(
                        ParticleTypes.FALLING_HONEY,
                        this.getX(), this.getY(), this.getZ(),
                        this.random.nextGaussian() * 0.1,
                        this.random.nextGaussian() * 0.1,
                        this.random.nextGaussian() * 0.1
                );
            }
        }
    }
}
