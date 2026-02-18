package org.cutt_promix.hqbdh_user_defined.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

/**
 * 油浸效果 - 水中浮力、雨中飞行、火焰伤害加倍
 */
public class OilSoakedEffect extends MobEffect {

    public OilSoakedEffect() {
        // 中性效果，颜色为金黄色（油的颜色）//这个的意思是？那如果粒子效果要采用渐变色怎么搞？
        super(MobEffectCategory.NEUTRAL, 0xFFD700);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        // 效果逻辑在事件处理器中实现
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        // 每tick都执行
        return true;
    }

    @Override
    public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributeMap, int amplifier) {
        super.removeAttributeModifiers(entity, attributeMap, amplifier);
        // 效果结束时的清理逻辑
    }
}
