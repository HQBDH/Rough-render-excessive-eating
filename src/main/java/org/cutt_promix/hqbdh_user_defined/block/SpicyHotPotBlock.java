package org.cutt_promix.hqbdh_user_defined.block;

public class SpicyHotPotBlock extends AbstractHotPotBlock {
    public SpicyHotPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public String getTopTexturePath() {
        return "hqbdh_user_defined:block/hot_pot_top_spicy";
    }
    @Override
    public String getUnderwaterOverlayTexture() {
        return "hqbdh_user_defined:misc/underwater_spicy";
    }
    @Override
    public int getSurfaceColor() {
        return 0xFFCC2200; // 深红色（红油锅底）
    }

    @Override
    public boolean canMixWithSpicy() {
        return false; // 自己就是红汤，不能和自己混合
    }

    @Override
    public boolean isSpicyPot() {
        return true;
    }
}
