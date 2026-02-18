package org.cutt_promix.hqbdh_user_defined.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public class HotPotSteamParticle extends TextureSheetParticle {

    private final SpriteSet sprites;
    private final float initialQuadSize;

    HotPotSteamParticle(ClientLevel level, double x, double y, double z,
                        double xSpeed, double ySpeed, double zSpeed,
                        SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;

        this.quadSize = 0.12f + this.random.nextFloat() * 0.08f;
        this.initialQuadSize = this.quadSize;

        this.xd = xSpeed + (this.random.nextDouble() - 0.5) * 0.005;
        this.yd = ySpeed + 0.015 + this.random.nextDouble() * 0.015;
        this.zd = zSpeed + (this.random.nextDouble() - 0.5) * 0.005;

        this.lifetime = 50 + this.random.nextInt(50);

        // 白色烟雾
        this.rCol = 0.95f + this.random.nextFloat() * 0.05f;
        this.gCol = 0.95f + this.random.nextFloat() * 0.05f;
        this.bCol = 0.95f + this.random.nextFloat() * 0.05f;
        this.alpha = 0.6f;

        this.gravity = -0.0005f;
        this.hasPhysics = false;

        // 初始帧
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        // 根据生命周期切换帧
        this.setSpriteFromAge(this.sprites);

        // 缓慢上升
        this.yd += 0.0005;
        this.move(this.xd, this.yd, this.zd);

        // 水平漂移衰减
        this.xd *= 0.95;
        this.zd *= 0.95;

        // 逐渐变大
        float lifeRatio = (float) this.age / (float) this.lifetime;
        this.quadSize = this.initialQuadSize * (1.0f + lifeRatio * 2.5f);

        // 渐隐
        if (lifeRatio > 0.4f) {
            this.alpha = 0.6f * (1.0f - (lifeRatio - 0.4f) / 0.6f);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new HotPotSteamParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}