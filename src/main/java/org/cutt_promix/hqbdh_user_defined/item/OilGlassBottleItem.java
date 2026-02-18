package org.cutt_promix.hqbdh_user_defined.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.cutt_promix.hqbdh_user_defined.entity.ThrownOilBottleEntity;

/**
 * 油瓶物品 - 右键直接投掷（像原版雪球/药水）
 */
public class OilGlassBottleItem extends Item {

    public OilGlassBottleItem(Properties properties) {
        super(properties);
    }

    @Override  // ← 必须加这个注解！(否则不使用该方法)
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        // 播放投掷音效
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS,
                0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));

        if (!level.isClientSide()) {
            // 创建投掷实体
            ThrownOilBottleEntity bottle = new ThrownOilBottleEntity(level, player);

            // 直接投掷，力度固定（与原版药水相同）
            bottle.shootFromRotation(player, player.getXRot(), player.getYRot(),
                    -20.0F, 0.5F, 1.0F);

            level.addFreshEntity(bottle);
        }

        // 统计
        player.awardStat(Stats.ITEM_USED.get(this));

        // 消耗物品（非创造模式）
        if (!player.getAbilities().instabuild) {
            itemStack.shrink(1);  // ← 注意：用 itemStack 不是 stack
        }

        // 添加冷却（防止投掷太快）
        player.getCooldowns().addCooldown(this, 2);  // 0.5秒冷却

        return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide());
    }
}
