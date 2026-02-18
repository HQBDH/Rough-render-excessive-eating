package org.cutt_promix.hqbdh_user_defined.mixin;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * Mixin Accessor - 用于访问LivingEntityRenderer的protected字段
 */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererAccessor<T extends LivingEntity, M extends EntityModel<T>> {

    /**
     * 获取渲染层列表
     */
    @Accessor("layers")
    List<RenderLayer<T, M>> hqbdh_getLayers();
}
