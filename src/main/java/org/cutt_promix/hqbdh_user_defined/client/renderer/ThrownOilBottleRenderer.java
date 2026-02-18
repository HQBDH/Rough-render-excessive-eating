package org.cutt_promix.hqbdh_user_defined.client.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.cutt_promix.hqbdh_user_defined.entity.ThrownOilBottleEntity;

/**
 * 投掷油瓶渲染器 - 使用物品模型渲染
 */
public class ThrownOilBottleRenderer extends ThrownItemRenderer<ThrownOilBottleEntity> {

    public ThrownOilBottleRenderer(EntityRendererProvider.Context context) {
        super(context, 1.0F, true);  // 缩放1.0，有阴影
    }
}
